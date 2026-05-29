package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BrainDump
import com.example.data.model.CategorizedItem
import com.example.data.repository.BrainDumpRepository
import com.example.data.repository.SortingResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BrainDumpViewModel(private val repository: BrainDumpRepository) : ViewModel() {

    val rawInputText = MutableStateFlow("")
    val isSorting = MutableStateFlow(false)
    val sortingStatus = MutableStateFlow<SortingResult?>(null)

    val rawDumps: StateFlow<List<BrainDump>> = repository.allBrainDumpsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categorizedItems: StateFlow<List<CategorizedItem>> = repository.allCategorizedItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onInputChange(text: String) {
        rawInputText.value = text
    }

    fun saveRawDump() {
        val text = rawInputText.value
        if (text.isNotBlank()) {
            viewModelScope.launch {
                repository.insertRawDump(text)
                rawInputText.value = ""
            }
        }
    }

    fun deleteRawDump(id: Int) {
        viewModelScope.launch {
            repository.deleteRawDumpById(id)
        }
    }

    fun toggleItemCompletion(item: CategorizedItem, isCompleted: Boolean) {
        viewModelScope.launch {
            repository.updateItemCompletion(item, isCompleted)
        }
    }

    fun editItemContent(item: CategorizedItem, newContent: String) {
        viewModelScope.launch {
            repository.updateItemContent(item, newContent)
        }
    }

    fun deleteCategorizedItem(id: Int) {
        viewModelScope.launch {
            repository.deleteCategorizedItemById(id)
        }
    }

    fun insertManualItem(content: String, category: String) {
        viewModelScope.launch {
            repository.insertManualCategorizedItem(content, category)
        }
    }

    fun triggerSort() {
        viewModelScope.launch {
            isSorting.value = true
            sortingStatus.value = null
            val result = repository.sortDailyDumps()
            sortingStatus.value = result
            isSorting.value = false
        }
    }

    fun clearSortingStatus() {
        sortingStatus.value = null
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearEverything()
        }
    }
}

class BrainDumpViewModelFactory(private val repository: BrainDumpRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BrainDumpViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BrainDumpViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
