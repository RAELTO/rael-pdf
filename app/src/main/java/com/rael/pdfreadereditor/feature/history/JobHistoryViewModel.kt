package com.rael.pdfreadereditor.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.data.database.entity.PdfJobEntity
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class JobHistoryViewModel(private val repository: PdfJobRepository) : ViewModel() {

    val jobs = repository.jobs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun deleteJob(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    fun clearAll() {
        viewModelScope.launch { repository.deleteAll() }
    }
}
