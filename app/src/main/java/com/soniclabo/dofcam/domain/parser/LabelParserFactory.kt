package com.soniclabo.dofcam.domain.parser

import com.soniclabo.dofcam.data.model.LabelData
import com.soniclabo.dofcam.domain.ocr.OcrResult
import com.soniclabo.dofcam.domain.ocr.OcrElement

object LabelParserFactory {

    private val parsers: List<LabelParser> = listOf(
        HardOffLabelParser(),
        GenericLabelParser()
    )

    // Anchor patterns to identify the main label block
    private val ANCHOR_PATTERNS = listOf(
        "メーカー名", "メーカ一名", "ﾒｰｶｰ名",
        "メーカー", "メーカ一", "ﾒｰｶｰ"
    )

    // Price pattern for extraction
    private val PRICE_NUMBER_PATTERN = Regex("""\d{1,3}(?:[,，\.]\d{3})+|\d{3,6}""")

    fun parse(ocrText: String): LabelData {
        val normalized = FieldExtractor.normalizeFullWidth(ocrText)
        val filtered = extractMainLabelBlock(normalized)
        val parser = parsers.first { it.canParse(filtered) }
        val result = parser.parse(filtered)
        return result.copy(rawOcrText = ocrText)
    }

    /**
     * Parse with position information.
     * Uses absolute Y position to identify tax-included price.
     * Tax-included price is typically at 60-80% from top of label.
     */
    fun parseWithPosition(ocrResult: OcrResult): LabelData {
        val normalized = FieldExtractor.normalizeFullWidth(ocrResult.fullText)
        val filtered = extractMainLabelBlock(normalized)
        val parser = parsers.first { it.canParse(filtered) }
        var result = parser.parse(filtered)

        // Try to find tax-included price using Y position
        val taxIncludedPrice = findPriceByPosition(ocrResult.elements)
        if (taxIncludedPrice != null && taxIncludedPrice != result.price) {
            result = result.copy(price = taxIncludedPrice)
        }

        return result.copy(rawOcrText = ocrResult.fullText)
    }

    /**
     * Find tax-included price by absolute Y position.
     * Y position: 55-85% from top (tax-included price zone)
     * Also corrects OCR misreads (O→0, D→0, ¥→4, etc.)
     */
    private fun findPriceByPosition(elements: List<OcrElement>): String? {
        data class PriceCandidate(
            val price: String,
            val value: Long,
            val relativeY: Float
        )

        val candidates = mutableListOf<PriceCandidate>()

        for (elem in elements) {
            // Skip if contains "本体価格" - we want tax-included
            if (elem.text.contains("本体価格")) continue

            // First, correct common OCR digit misreads (O→0, D→0, etc.)
            val correctedText = correctOcrDigits(elem.text)
            val normalizedText = FieldExtractor.normalizeFullWidth(correctedText)

            // Skip if looks like a model number (contains letters before/after digits)
            // Check AFTER OCR correction so "39,6O0" → "39,600" won't be flagged
            if (looksLikeModelNumber(normalizedText)) continue

            val match = PRICE_NUMBER_PATTERN.find(normalizedText) ?: continue

            var priceStr = match.value
            var digits = priceStr.replace(Regex("""[,，\.]"""), "")

            // Correct ¥→4 misread: 43300 → 3300, 45500 → 5500
            // Pattern: starts with 4, followed by 4-5 digits
            if (digits.length in 5..6 && digits.startsWith("4")) {
                val corrected = digits.substring(1)
                val correctedValue = corrected.toLongOrNull()
                // Only correct if result is reasonable price (1000-99999)
                if (correctedValue != null && correctedValue in 1000..99999) {
                    digits = corrected
                }
            }

            // Skip date-like numbers (YYMMDD)
            if (digits.length == 6 && looksLikeDate(digits)) continue

            val value = digits.toLongOrNull() ?: continue
            // Skip too small or too large
            if (value < 100 || value > 999999) continue

            candidates.add(PriceCandidate(
                price = formatPrice(digits),
                value = value,
                relativeY = elem.relativeY
            ))
        }

        if (candidates.isEmpty()) return null

        // Prefer prices in the 55-85% Y range (tax-included price zone)
        val inTargetZone = candidates.filter { it.relativeY in 0.55f..0.85f }
        if (inTargetZone.isNotEmpty()) {
            return inTargetZone.maxByOrNull { it.value }?.price
        }

        // Fallback: return largest price overall
        return candidates.maxByOrNull { it.value }?.price
    }

    /**
     * Correct common OCR misreads for digits.
     * O/o → 0, D → 0, I/l → 1, S → 5, B → 8
     */
    private fun correctOcrDigits(text: String): String {
        // Only correct if the text looks like it could be a price (has some digits and common misread chars)
        if (!text.contains(Regex("""[\d,，OoDIlSB]"""))) return text

        return text
            .replace('O', '0')
            .replace('o', '0')
            .replace('D', '0')
            .replace('I', '1')
            .replace('l', '1')
            .replace('S', '5')
            .replace('B', '8')
    }

    /**
     * Check if text looks like a model number (e.g., "T7400", "H110M-HDV")
     * Model numbers typically have letters adjacent to digits.
     */
    private fun looksLikeModelNumber(text: String): Boolean {
        // Pattern: letter immediately before or after a digit sequence
        return Regex("""[A-Za-z]\d|\d[A-Za-z]""").containsMatchIn(text)
    }

    private fun looksLikeDate(digits: String): Boolean {
        if (digits.length != 6) return false
        val yy = digits.substring(0, 2).toIntOrNull() ?: return false
        val mm = digits.substring(2, 4).toIntOrNull() ?: return false
        val dd = digits.substring(4, 6).toIntOrNull() ?: return false
        return yy in 15..30 && mm in 1..12 && dd in 1..31
    }

    private fun formatPrice(digits: String): String {
        val value = digits.toLongOrNull() ?: return digits
        return "%,d".format(value)
    }

    private fun extractMainLabelBlock(text: String): String {
        val lines = text.lines()

        var anchorIndex = -1
        for ((i, line) in lines.withIndex()) {
            if (ANCHOR_PATTERNS.any { line.contains(it) }) {
                anchorIndex = i
                break
            }
        }

        if (anchorIndex < 0) return text

        val startIndex = maxOf(0, anchorIndex - 3)
        val endIndex = minOf(lines.size, anchorIndex + 13)

        return lines.subList(startIndex, endIndex).joinToString("\n")
    }
}
