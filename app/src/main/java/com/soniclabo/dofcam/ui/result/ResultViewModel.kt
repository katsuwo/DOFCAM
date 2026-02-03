package com.soniclabo.dofcam.ui.result

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soniclabo.dofcam.data.model.LabelData
import com.soniclabo.dofcam.domain.ocr.TextRecognitionService
import com.soniclabo.dofcam.domain.parser.FieldExtractor
import com.soniclabo.dofcam.ui.PreprocessingInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ResultViewModel : ViewModel() {

    private val textRecognitionService = TextRecognitionService()

    private val _editableData = MutableStateFlow(LabelData())
    val editableData: StateFlow<LabelData> = _editableData.asStateFlow()

    private val _showRawText = MutableStateFlow(false)
    val showRawText: StateFlow<Boolean> = _showRawText.asStateFlow()

    private val _showImagePreview = MutableStateFlow(false)
    val showImagePreview: StateFlow<Boolean> = _showImagePreview.asStateFlow()

    private val _preprocessingInfo = MutableStateFlow(PreprocessingInfo())
    val preprocessingInfo: StateFlow<PreprocessingInfo> = _preprocessingInfo.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    fun initFromLabelData(data: LabelData) {
        _editableData.value = data
    }

    fun setPreprocessingInfo(info: PreprocessingInfo) {
        _preprocessingInfo.value = info
    }

    fun updateProductName(value: String) {
        _editableData.value = _editableData.value.copy(productName = value)
    }

    fun updateMaker(value: String) {
        _editableData.value = _editableData.value.copy(maker = value)
    }

    fun updateModelNumber(value: String) {
        _editableData.value = _editableData.value.copy(modelNumber = value)
    }

    fun updatePrice(value: String) {
        _editableData.value = _editableData.value.copy(price = value)
    }

    fun toggleRawText() {
        _showRawText.value = !_showRawText.value
    }

    fun toggleImagePreview() {
        _showImagePreview.value = !_showImagePreview.value
    }

    /**
     * Extract price from a cropped bitmap region.
     */
    fun extractPriceFromRegion(bitmap: Bitmap) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val ocrText = textRecognitionService.recognizeFromBitmap(bitmap)
                if (ocrText.isNotBlank()) {
                    // Extract price from the OCR text
                    val price = FieldExtractor.extractPrice(ocrText)
                    if (price.isNotEmpty()) {
                        _editableData.value = _editableData.value.copy(price = price)
                    } else {
                        // If no price pattern found, use the raw text (cleaned up)
                        val cleaned = ocrText.trim().replace("\n", " ")
                        _editableData.value = _editableData.value.copy(price = cleaned)
                    }
                }
            } finally {
                bitmap.recycle()
                _isProcessing.value = false
            }
        }
    }

    /**
     * Extract product name from a cropped bitmap region.
     */
    fun extractProductNameFromRegion(bitmap: Bitmap) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val ocrText = textRecognitionService.recognizeFromBitmap(bitmap)
                if (ocrText.isNotBlank()) {
                    val cleaned = ocrText.trim().replace("\n", " ")
                    _editableData.value = _editableData.value.copy(productName = cleaned)
                }
            } finally {
                bitmap.recycle()
                _isProcessing.value = false
            }
        }
    }

    /**
     * Extract maker from a cropped bitmap region.
     */
    fun extractMakerFromRegion(bitmap: Bitmap) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val ocrText = textRecognitionService.recognizeFromBitmap(bitmap)
                if (ocrText.isNotBlank()) {
                    val cleaned = ocrText.trim().replace("\n", " ")
                    _editableData.value = _editableData.value.copy(maker = cleaned)
                }
            } finally {
                bitmap.recycle()
                _isProcessing.value = false
            }
        }
    }

    /**
     * Extract model number from a cropped bitmap region.
     */
    fun extractModelNumberFromRegion(bitmap: Bitmap) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val ocrText = textRecognitionService.recognizeFromBitmap(bitmap)
                if (ocrText.isNotBlank()) {
                    val cleaned = ocrText.trim().replace("\n", " ")
                    _editableData.value = _editableData.value.copy(modelNumber = cleaned)
                }
            } finally {
                bitmap.recycle()
                _isProcessing.value = false
            }
        }
    }
}
