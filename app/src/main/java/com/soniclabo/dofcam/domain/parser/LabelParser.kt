package com.soniclabo.dofcam.domain.parser

import com.soniclabo.dofcam.data.model.LabelData

interface LabelParser {
    fun canParse(ocrText: String): Boolean
    fun parse(ocrText: String): LabelData
}
