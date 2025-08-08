package com.vikas.cloudnotes.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vikas.cloudnotes.data.repository.OcrRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DocumentScanUiState(
    val isProcessing: Boolean = false,
    val extractedText: String? = null,
    val error: String? = null
)

class DocumentScanViewModel(
    private val ocrRepository: OcrRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DocumentScanUiState())
    val uiState: StateFlow<DocumentScanUiState> = _uiState.asStateFlow()

    fun processImage(bitmap: Bitmap) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(
                    isProcessing = true,
                    error = null
                )

                println("DocumentScanViewModel: Starting OCR processing for bitmap ${bitmap.width}x${bitmap.height}")

                ocrRepository.extractTextFromImage(bitmap)
                    .onSuccess { extractedText ->
                        println("DocumentScanViewModel: OCR successful, extracted ${extractedText.length} characters")
                        _uiState.value = _uiState.value.copy(
                            isProcessing = false,
                            extractedText = extractedText,
                            error = null
                        )
                    }
                    .onFailure { exception ->
                        println("DocumentScanViewModel: OCR failed: ${exception.message}")
                        _uiState.value = _uiState.value.copy(
                            isProcessing = false,
                            error = exception.message ?: "Failed to extract text from image"
                        )
                    }
            } catch (e: Exception) {
                println("DocumentScanViewModel: Unexpected error: ${e.message}")
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    error = "Unexpected error: ${e.message}"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun resetState() {
        _uiState.value = DocumentScanUiState()
    }

    companion object {
        fun provideFactory(ocrRepository: OcrRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DocumentScanViewModel(ocrRepository) as T
                }
            }
    }
}
