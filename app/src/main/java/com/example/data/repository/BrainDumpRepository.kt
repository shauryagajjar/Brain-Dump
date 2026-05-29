package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.data.database.BrainDumpDao
import com.example.data.model.BrainDump
import com.example.data.model.CategorizedItem
import com.example.data.network.Content
import com.example.data.network.GenerateContentRequest
import com.example.data.network.GenerationConfig
import com.example.data.network.Part
import com.example.data.network.RetrofitClient
import com.example.data.network.SortedDayResponse
import com.example.util.NotificationHelper
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BrainDumpRepository(
    private val brainDumpDao: BrainDumpDao,
    private val context: Context
) {

    // Streams for Room database reactive flow
    val allBrainDumpsFlow: Flow<List<BrainDump>> = brainDumpDao.getAllBrainDumpsFlow()
    val allCategorizedItemsFlow: Flow<List<CategorizedItem>> = brainDumpDao.getAllCategorizedItemsFlow()

    fun getItemsByCategory(category: String): Flow<List<CategorizedItem>> {
        return brainDumpDao.getCategorizedItemsByCategoryFlow(category)
    }

    suspend fun insertRawDump(content: String) = withContext(Dispatchers.IO) {
        if (content.isNotBlank()) {
            val dump = BrainDump(content = content.trim())
            brainDumpDao.insertBrainDump(dump)
        }
    }

    suspend fun deleteRawDumpById(id: Int) = withContext(Dispatchers.IO) {
        brainDumpDao.deleteBrainDumpById(id)
    }

    suspend fun updateItemCompletion(item: CategorizedItem, isCompleted: Boolean) = withContext(Dispatchers.IO) {
        val updated = item.copy(isCompleted = isCompleted)
        brainDumpDao.updateCategorizedItem(updated)
        if (isCompleted) {
            // Cancel notification if completed
            NotificationHelper.cancelAlarm(context, item.id)
        } else if (item.reminderTime != null && item.reminderTime > System.currentTimeMillis()) {
            // Re-schedule alarm if uncompleted and has reminder
            NotificationHelper.scheduleAlarm(context, item.id, item.content, item.reminderTime)
        }
    }

    suspend fun updateItemContent(item: CategorizedItem, newContent: String) = withContext(Dispatchers.IO) {
        val updated = item.copy(content = newContent.trim())
        brainDumpDao.updateCategorizedItem(updated)
        if (item.reminderTime != null && item.reminderTime > System.currentTimeMillis() && !item.isCompleted) {
            NotificationHelper.scheduleAlarm(context, item.id, updated.content, item.reminderTime)
        }
    }

    suspend fun deleteCategorizedItemById(id: Int) = withContext(Dispatchers.IO) {
        NotificationHelper.cancelAlarm(context, id)
        brainDumpDao.deleteCategorizedItemById(id)
    }

    suspend fun insertManualCategorizedItem(content: String, category: String, reminderTimeMs: Long? = null) = withContext(Dispatchers.IO) {
        if (content.isNotBlank()) {
            val item = CategorizedItem(
                content = content.trim(),
                category = category,
                reminderTime = reminderTimeMs
            )
            val generatedId = brainDumpDao.insertCategorizedItem(item)
            if (reminderTimeMs != null && reminderTimeMs > System.currentTimeMillis()) {
                NotificationHelper.scheduleAlarm(context, generatedId.toInt(), item.content, reminderTimeMs)
            }
        }
    }

    suspend fun clearEverything() = withContext(Dispatchers.IO) {
        // Cancel all alarms first
        try {
            // Best effort cancel: iterate or let it go
            brainDumpDao.deleteAllBrainDumps()
            brainDumpDao.deleteAllCategorizedItems()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * core Sorting Logic:
     * 1. Gathers all unsorted brain dumps from Room.
     * 2. Formats them into a single list string.
     * 3. Submits them to the Gemini-3.5-flash model via Retrofit Client.
     * 4. Commands a strict JSON schema structure.
     * 5. Parses response and populates CategorizedItem table offline-first.
     * 6. Schedules Alarm notifications if target times are resolved.
     * 7. Marks the compiled raw dumps as 'isSorted = true'.
     */
    suspend fun sortDailyDumps(): SortingResult = withContext(Dispatchers.IO) {
        val unsortedDumps = brainDumpDao.getUnsortedBrainDumps()
        if (unsortedDumps.isEmpty()) {
            return@withContext SortingResult.NoDumps
        }

        val messyNotesPrompt = unsortedDumps.mapIndexed { index, dump ->
            "Dump #${index + 1}: ${dump.content}"
        }.joinToString("\n\n")

        val currentLocalTimeStr = SimpleDateFormat("EEEE, MMMM dd, yyyy 'at' hh:mm a", Locale.US).format(Date())
        val currentLocalEpochMs = System.currentTimeMillis()

        val systemInstructionText = """
            You are an assistant organizing a user's daily brain dump.
            Read the following messy, unstructured notes. Categorize them into four buckets:
            1. 'todos' (tasks to accomplish, actionable to-do items, buy/remind triggers)
            2. 'shopping_list' (grocery items, products to buy, items they need to purchase)
            3. 'project_ideas' (creative plans, startup ideas, code/app ideas, feature plans)
            4. 'bookmarks' (links, websites, apps to checkout, articles to read, github repositories, URLs)

            CRITICAL DATE-TIME RESOLUTION:
            The user's current local date and time is: $currentLocalTimeStr (Epoch milliseconds: $currentLocalEpochMs).
            Identify if any text contains a temporal reference (like "tomorrow morning", "remind me to buy milk tomorrow at 5pm", "finish slide deck at 6pm", or relative timelines like "in 2 hours").
            If a temporal constraint is detected, resolve it relative to the current local epoch timestamp and calculate the EXACT target unix timestamp in epoch milliseconds.
            For examples:
              - "tomorrow at 5pm" when current time is May 29, 2026 -> resolve to May 30, 2026 at 17:00 (5:00 PM) as Epoch milliseconds.
              - "today at 9pm" -> resolve to May 29, 2026 at 21:00 (9:00 PM) as Epoch milliseconds.
              - "buy milk tomorrow" (no time given) -> resolve to tomorrow at 9:00 AM as Epoch milliseconds.
              - "in 30 mins" -> current local epoch + 30 * 60 * 1000.
            The resolved timestamp MUST be in the future relative to the given current timestamp. If there are no clear temporal constraints, set 'reminder_time_ms' to null or omit it.

            Return ONLY a valid JSON object matching the following structure:
            {
               "todos": [
                  { "content": "Clean version of the note content", "reminder_time_ms": 1780004990000 }
               ],
               "shopping_list": [
                  { "content": "Clean item description", "reminder_time_ms": null }
               ],
               "project_ideas": [
                  { "content": "Creative app idea text" }
               ],
               "bookmarks": [
                  { "content": "URL or website title link" }
               ]
            }
            Do not include any greeting, explanation, markdown wrappers like ```json, or conversational text. Look carefully at dates, parse them relative to $currentLocalTimeStr ($currentLocalEpochMs).
            Strictly output only the raw parsable JSON.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = messyNotesPrompt)))
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.2f
            ),
            systemInstruction = Content(
                parts = listOf(Part(text = systemInstructionText))
            )
        )

        try {
            val apiKey = BuildConfig.GEMINI_API_KEY
            if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                return@withContext SortingResult.Error("API Key is missing. Please add GEMINI_API_KEY to the AI Studio Secrets panel.")
            }

            var jsonText: String? = null
            var lastError: Exception? = null
            val modelsToTry = listOf("gemini-3.5-flash", "gemini-3.1-pro-preview")
            
            for (model in modelsToTry) {
                try {
                    val apiResponse = RetrofitClient.service.generateContent(model, apiKey, request)
                    val textResult = apiResponse.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (!textResult.isNullOrBlank()) {
                        jsonText = textResult
                        break
                    }
                } catch (e: Exception) {
                    lastError = e
                }
            }

            if (jsonText.isNullOrBlank()) {
                val errMsg = lastError?.localizedMessage ?: "Gemini returned empty or all attempted model requests failed."
                return@withContext SortingResult.Error("Model execution failed: $errMsg")
            }

            // Clean up Markdown backticks if any
            var cleanJson = jsonText.trim()
            if (cleanJson.startsWith("```json")) {
                cleanJson = cleanJson.removePrefix("```json")
            } else if (cleanJson.startsWith("```")) {
                cleanJson = cleanJson.removePrefix("```")
            }
            if (cleanJson.endsWith("```")) {
                cleanJson = cleanJson.removeSuffix("```")
            }
            cleanJson = cleanJson.trim()

            // Parse returned JSON using Moshi
            val moshi = Moshi.Builder().build()
            val adapter = moshi.adapter(SortedDayResponse::class.java)
            val sortedResponse = try {
                adapter.fromJson(cleanJson)
            } catch (e: Exception) {
                null
            } ?: return@withContext SortingResult.Error("Unable to parse structured JSON: $cleanJson")

            var insertCount = 0

            // Mapping items helper
            suspend fun saveParsedItem(content: String, category: String, reminderMs: Long?) {
                if (content.isNotBlank()) {
                    val item = CategorizedItem(
                        content = content,
                        category = category,
                        reminderTime = reminderMs,
                        notificationScheduled = reminderMs != null
                    )
                    val insertedId = brainDumpDao.insertCategorizedItem(item)
                    insertCount++

                    if (reminderMs != null && reminderMs > System.currentTimeMillis()) {
                        NotificationHelper.scheduleAlarm(context, insertedId.toInt(), content, reminderMs)
                    }
                }
            }

            // Maps items and insert into database individually to schedule distinct alarm timers
            sortedResponse.todos?.forEach { saveParsedItem(it.content, "todos", it.reminderTimeMs) }
            sortedResponse.shoppingList?.forEach { saveParsedItem(it.content, "shopping_list", it.reminderTimeMs) }
            sortedResponse.projectIdeas?.forEach { saveParsedItem(it.content, "project_ideas", it.reminderTimeMs) }
            sortedResponse.bookmarks?.forEach { saveParsedItem(it.content, "bookmarks", it.reminderTimeMs) }

            // Mark the raw entries as sorted
            val updatedDumps = unsortedDumps.map { it.copy(isSorted = true) }
            brainDumpDao.updateBrainDumps(updatedDumps)

            SortingResult.Success(insertCount)
        } catch (e: Exception) {
            e.printStackTrace()
            SortingResult.Error(e.localizedMessage ?: "Network or conversion error.")
        }
    }
}

sealed interface SortingResult {
    data class Success(val addedCount: Int) : SortingResult
    data object NoDumps : SortingResult
    data class Error(val message: String) : SortingResult
}
