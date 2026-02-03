package com.soniclabo.dofcam.domain.parser

import com.soniclabo.dofcam.data.model.LabelData
import com.soniclabo.dofcam.data.model.LabelType
import com.soniclabo.dofcam.data.model.StoreType

class GenericLabelParser : LabelParser {

    override fun canParse(ocrText: String): Boolean = true

    override fun parse(ocrText: String): LabelData {
        val price = FieldExtractor.extractPrice(ocrText)
        val maker = FieldExtractor.extractMaker(ocrText)
        val modelNumber = FieldExtractor.extractModelNumber(ocrText)
        val productName = FieldExtractor.extractProductName(ocrText)

        return LabelData(
            productName = productName,
            maker = maker,
            modelNumber = modelNumber,
            price = price,
            labelType = LabelType.UNKNOWN,
            storeType = StoreType.UNKNOWN,
            rawOcrText = ocrText
        )
    }
}
