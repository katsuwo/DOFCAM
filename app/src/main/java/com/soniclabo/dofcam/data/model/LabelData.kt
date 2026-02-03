package com.soniclabo.dofcam.data.model

data class LabelData(
    val productName: String = "",
    val maker: String = "",
    val modelNumber: String = "",
    val price: String = "",
    val labelType: LabelType = LabelType.UNKNOWN,
    val storeType: StoreType = StoreType.UNKNOWN,
    val rawOcrText: String = ""
)
