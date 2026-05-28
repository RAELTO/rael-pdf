package com.rael.pdfreadereditor.feature.protect

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class ProtectPdfViewModel(
    private val transformEngine: PdfTransformEngine,
    private val fileStore: AppFileStore,
    private val jobRepository: PdfJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ProtectPdfUiState())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<ProtectPdfEvent>()
    val events = _events.asSharedFlow()

    private var pendingExportFile: File? = null

    fun setMode(mode: ProtectMode) = _state.update { it.copy(mode = mode, error = null) }

    fun importDocument(uri: Uri) {
        viewModelScope.launch {
            try {
                val imported = fileStore.importDocument(uri)
                val count = runCatching { transformEngine.getPageCount(imported.file) }.getOrDefault(0)
                _state.update { it.copy(sourceFile = imported.file, sourceName = imported.displayName, pageCount = count, error = null) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Error al abrir el archivo") }
            }
        }
    }

    fun setPassword(value: String) = _state.update { it.copy(password = value) }
    fun togglePasswordVisible() = _state.update { it.copy(passwordVisible = !it.passwordVisible) }

    fun apply() {
        val src = _state.value.sourceFile ?: return
        val pwd = _state.value.password
        if (pwd.isBlank()) { _state.update { it.copy(error = "Introduce una contraseña") }; return }

        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                val prefix = if (_state.value.mode == ProtectMode.PROTECT) "protegido_" else "desbloqueado_"
                val name = "$prefix${_state.value.sourceName}"
                val out = fileStore.createOutputFile(name)
                if (_state.value.mode == ProtectMode.PROTECT) {
                    transformEngine.protect(src, pwd, out)
                } else {
                    transformEngine.unlock(src, pwd, out)
                }
                val count = runCatching { transformEngine.getPageCount(out) }.getOrDefault(0)
                _state.update { it.copy(pageCount = count) }
                val jobType = if (_state.value.mode == ProtectMode.PROTECT) "protect" else "unlock"
                runCatching { jobRepository.record(jobType, _state.value.sourceName, name, "success") }
                pendingExportFile = out
                _events.emit(ProtectPdfEvent.ReadyToExport(out, name))
            } catch (e: Exception) {
                val jobType = if (_state.value.mode == ProtectMode.PROTECT) "protect" else "unlock"
                runCatching { jobRepository.record(jobType, _state.value.sourceName, "", "failed", e.message) }
                _state.update { it.copy(error = e.toUserMessage()) }
            } finally {
                _state.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun exportToUri(uri: Uri) {
        val file = pendingExportFile ?: return
        viewModelScope.launch { runCatching { fileStore.exportToUri(file, uri) } }
    }

    private fun Exception.toUserMessage(): String {
        val message = message.orEmpty()
        return when {
            message.contains("decrypt", ignoreCase = true) ||
                    message.contains("password", ignoreCase = true) ->
                "No se pudo desbloquear el PDF. Verifica la contraseña."
            else -> message.ifBlank { "Error al procesar el archivo" }
        }
    }
}
