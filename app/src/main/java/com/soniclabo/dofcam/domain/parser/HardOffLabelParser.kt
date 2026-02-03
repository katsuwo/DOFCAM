package com.soniclabo.dofcam.domain.parser

import com.soniclabo.dofcam.data.model.LabelData
import com.soniclabo.dofcam.data.model.LabelType
import com.soniclabo.dofcam.data.model.StoreType

class HardOffLabelParser : LabelParser {

    private val identifiers = listOf("HARD", "ハードオフ", "HARDOFF", "HARD OFF", "HARD・OFF")
    private val junkIdentifiers = listOf("ジャンク", "ジャンク品")
    private val reuseIdentifiers = listOf("リユース", "リユース品")

    override fun canParse(ocrText: String): Boolean {
        val upper = ocrText.uppercase()
        return identifiers.any { upper.contains(it.uppercase()) } ||
                junkIdentifiers.any { ocrText.contains(it) } ||
                reuseIdentifiers.any { ocrText.contains(it) }
    }

    override fun parse(ocrText: String): LabelData {
        val labelType = detectLabelType(ocrText)

        val productName = FieldExtractor.extractProductName(ocrText)
        val maker = FieldExtractor.extractMaker(ocrText)
        val modelNumber = FieldExtractor.extractModelNumber(ocrText)
        val price = FieldExtractor.extractPrice(ocrText)

        return LabelData(
            productName = productName,
            maker = maker,
            modelNumber = modelNumber,
            price = price,
            labelType = labelType,
            storeType = StoreType.HARD_OFF,
            rawOcrText = ocrText
        )
    }

    private fun detectLabelType(text: String): LabelType {
        return when {
            junkIdentifiers.any { text.contains(it) } -> LabelType.JUNK
            reuseIdentifiers.any { text.contains(it) } -> LabelType.REUSE
            else -> LabelType.UNKNOWN
        }
    }
}
