package com.soniclabo.dofcam.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.soniclabo.dofcam.data.model.LabelData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PreprocessingInfo(
    val originalImageUri: Uri? = null,
    val preprocessedImageUri: Uri? = null,
    val labelDetected: Boolean = false,
    val perspectiveCorrected: Boolean = false,
    val deskewCorrected: Boolean = false
)

class SharedLabelViewModel : ViewModel() {

    private val _labelData = MutableStateFlow(LabelData())
    val labelData: StateFlow<LabelData> = _labelData.asStateFlow()

    private val _preprocessingInfo = MutableStateFlow(PreprocessingInfo())
    val preprocessingInfo: StateFlow<PreprocessingInfo> = _preprocessingInfo.asStateFlow()

    fun setLabelData(data: LabelData) {
        _labelData.value = data
    }

    fun setPreprocessingInfo(info: PreprocessingInfo) {
        _preprocessingInfo.value = info
    }

    fun clear() {
        _labelData.value = LabelData()
        _preprocessingInfo.value = PreprocessingInfo()
    }
}
