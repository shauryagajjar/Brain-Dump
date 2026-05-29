package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categorized_items")
data class CategorizedItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val content: String,
    val category: String, // "todos", "shopping_list", "project_ideas", "bookmarks"
    val timestamp: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false,
    val reminderTime: Long? = null, // epoch millis parsed by Gemini
    val notificationScheduled: Boolean = false
)
