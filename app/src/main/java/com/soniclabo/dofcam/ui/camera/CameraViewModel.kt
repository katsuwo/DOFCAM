package com.soniclabo.dofcam.ui.camera

import android.app.Application
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.soniclabo.dofcam.data.exif.ExifDataHelper
import com.soniclabo.dofcam.data.model.LabelData
import com.soniclabo.dofcam.domain.ocr.TextRecognitionService
import com.soniclabo.dofcam.domain.parser.LabelParserFactory
import com.soniclabo.dofcam.ui.PreprocessingInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val textRecognitionService = TextRecognitionService()

    private val _uiState = MutableStateFlow<CameraUiState>(CameraUiState.Idle)
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    /**
     * Process an image from Document Scanner or Gallery.
     * No OpenCV preprocessing - the image is already cropped/corrected by Document Scanner.
     */
    fun processScannedImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = CameraUiState.Processing
            try {
                val context = getApplication<Application>()

                // Check for existing EXIF data (from previous scan)
                val existingData = withContext(Dispatchers.IO) {
                    ExifDataHelper.readLabelData(context, uri)
                }
                if (existingData != null) {
                    Log.d(TAG, "=== Found existing EXIF data ===")
                    Log.d(TAG, "EXIF productName='${existingData.productName}'")
                    Log.d(TAG, "EXIF maker='${existingData.maker}'")
                    Log.d(TAG, "EXIF modelNumber='${existingData.modelNumber}'")
                    Log.d(TAG, "EXIF price='${existingData.price}'")
                    Log.d(TAG, "EXIF labelType=${existingData.labelType}")
                    Log.d(TAG, "EXIF storeType=${existingData.storeType}")
                    Log.d(TAG, "=== End EXIF data ===")
                }

                // Load bitmap from URI
                val bitmap = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }

                if (bitmap == null) {
                    _uiState.value = CameraUiState.Error("画像の読み込みに失敗しました")
                    return@launch
                }

                Log.d(TAG, "Loaded bitmap: ${bitmap.width}x${bitmap.height}")

                // Run OCR with position information
                val ocrResult = try {
                    textRecognitionService.recognizeWithPosition(bitmap)
                } finally {
                    bitmap.recycle()
                }

                if (ocrResult.fullText.isBlank()) {
                    _uiState.value = CameraUiState.Error("テキストを検出できませんでした")
                    return@launch
                }

                Log.d(TAG, "=== OCR Raw Text ===")
                ocrResult.elements.forEachIndexed { i, elem ->
                    Log.d(TAG, "LINE[$i]: '${elem.text}' (x=${String.format("%.0f", elem.relativeX * 100)}%, y=${String.format("%.0f", elem.relativeY * 100)}%)")
                }
                Log.d(TAG, "=== End OCR Text ===")

                // Parse the OCR result using position info for price selection
                val labelData = LabelParserFactory.parseWithPosition(ocrResult)
                Log.d(TAG, "=== Parsed Result ===")
                Log.d(TAG, "labelType=${labelData.labelType}")
                Log.d(TAG, "productName='${labelData.productName}'")
                Log.d(TAG, "maker='${labelData.maker}'")
                Log.d(TAG, "modelNumber='${labelData.modelNumber}'")
                Log.d(TAG, "price='${labelData.price}'")

                val preprocessingInfo = PreprocessingInfo(
                    originalImageUri = uri,
                    preprocessedImageUri = uri,  // Same as original (no preprocessing)
                    labelDetected = true,        // Document Scanner handles detection
                    perspectiveCorrected = true, // Document Scanner handles correction
                    deskewCorrected = true       // Document Scanner handles deskew
                )

                _uiState.value = CameraUiState.Success(labelData, preprocessingInfo)
            } catch (e: Exception) {
                Log.e(TAG, "OCR processing failed", e)
                _uiState.value = CameraUiState.Error("OCR処理に失敗しました: ${e.message}")
            }
        }
    }

    fun resetState() {
        _uiState.value = CameraUiState.Idle
    }

    companion object {
        private const val TAG = "CameraViewModel"
    }
}

sealed class CameraUiState {
    data object Idle : CameraUiState()
    data object Processing : CameraUiState()
    data class Success(val labelData: LabelData, val preprocessingInfo: PreprocessingInfo = PreprocessingInfo()) : CameraUiState()
    data class Error(val message: String) : CameraUiState()
}
