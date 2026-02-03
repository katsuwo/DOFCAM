package com.soniclabo.dofcam.domain.parser

object FieldExtractor {

    private val PRICE_PATTERNS = listOf(
        Regex("""¥\s*((?:\d{1,3}(?:[,，]\d{3})+|\d{1,7}))\s*[-\s]"""),
        Regex("""¥\s*((?:\d{1,3}(?:[,，]\d{3})+|\d{1,7}))"""),
        Regex("""((?:\d{1,3}(?:[,，]\d{3})+|\d{1,7}))円"""),
        Regex("""((?:\d{1,3}(?:[,，]\d{3})+|\d{1,7}))\s*(?:\(\s*税込\s*\))"""),
        Regex("""((?:\d{1,3}(?:[,，]\d{3})+|\d{1,7}))\s*(?:\+\s*税)"""),
    )

    private val PRODUCT_NAME_LABELS = listOf("品名", "品 名", " 名", "活名")
    private val MAKER_LABELS = listOf(
        "メーカー名", "メーカ一名", "ﾒｰｶｰ名",
        "メーカー", "メーカ一", "ﾒｰｶｰ",
        "ーカー",
        "メーカ"
    )
    private val MODEL_LABELS = listOf("型番", "型 番", "型式")
    private val NOTES_LABELS = listOf("備考")

    private val SKIP_LINES = listOf(
        "ジャンク品", "ジャンク", "リユース品", "リユース",
        "HARD", "税込", "税抜", "本体価格"
    )

    private val SKIP_LINE_PATTERNS = listOf(
        Regex("""[ジシ][ャヤ]ンク"""),
    )

    private val BARE_NUMBER_PATTERN = Regex("""^(\d{1,3}(?:[,\.]\d{3})+|\d{3,6})\s*[-ー]?\s*$""")

    fun normalizeFullWidth(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) {
            val normalized = when (c) {
                '￥' -> '¥'
                '，' -> ','
                in '０'..'９' -> ('0'.code + (c.code - '０'.code)).toChar()
                else -> c
            }
            sb.append(normalized)
        }
        return sb.toString()
    }

    private fun formatPrice(price: String): String {
        val digits = price.replace(",", "")
        val value = digits.toLongOrNull() ?: return price
        return "%,d".format(value)
    }

    fun extractPrice(text: String): String {
        val normalized = normalizeFullWidth(text)
        val lines = normalized.lines()
        val candidates = mutableListOf<Pair<Long, String>>()
        val basePrice = extractBasePrice(lines)

        for (line in lines) {
            if (line.contains("本体価格")) continue
            for (pattern in PRICE_PATTERNS) {
                val match = pattern.find(line)
                if (match != null) {
                    val price = match.groupValues[1].replace("，", ",")
                    val digits = price.replace(",", "")
                    val value = digits.toLongOrNull()
                    if (value != null && !looksLikeDate(digits)) {
                        candidates.add(Pair(value, formatPrice(price)))
                    }
                    break
                }
            }
        }
        if (candidates.isNotEmpty()) {
            val best = selectBestPrice(candidates, basePrice)
            if (best != null) return best
        }

        for (pattern in PRICE_PATTERNS) {
            for (match in pattern.findAll(normalized)) {
                val preceding = normalized.substring(maxOf(0, match.range.first - 5), match.range.first)
                if ("本体" in preceding || "価格" in preceding) continue
                val price = match.groupValues[1].replace("，", ",")
                val digits = price.replace(",", "")
                val value = digits.toLongOrNull()
                if (value != null && !looksLikeDate(digits)) {
                    candidates.add(Pair(value, formatPrice(price)))
                }
            }
        }
        if (candidates.isNotEmpty()) {
            val best = selectBestPrice(candidates, basePrice)
            if (best != null) return best
        }

        val barePrice = extractBarePrice(lines)

        if (barePrice.isNotEmpty() && basePrice != null) {
            val bareValue = barePrice.replace(",", "").toLongOrNull()
            val expectedTaxIncluded = (basePrice * 1.1).toLong()
            if (bareValue != null && bareValue > expectedTaxIncluded * 3) {
                val corrected = correctYenMisreadAs4(barePrice, expectedTaxIncluded)
                if (corrected != null) return corrected
                return formatPrice(expectedTaxIncluded.toString())
            }
        }

        return barePrice
    }

    private fun correctYenMisreadAs4(price: String, expectedTaxIncluded: Long): String? {
        if (price.isEmpty()) return null
        val digits = price.replace(",", "")
        if (digits.length < 4 || digits[0] != '4') return null
        val withoutFirst = digits.substring(1)
        val correctedValue = withoutFirst.toLongOrNull() ?: return null
        val tolerance = (expectedTaxIncluded * 0.3).toLong()
        if (correctedValue in (expectedTaxIncluded - tolerance)..(expectedTaxIncluded + tolerance)) {
            return formatPrice(withoutFirst)
        }
        return null
    }

    private fun extractBasePrice(lines: List<String>): Long? {
        for (line in lines) {
            if (line.contains("本体価格")) {
                val afterLabel = line.substringAfter("本体価格")
                val cleaned = afterLabel.replace(Regex("""[^0-9,]"""), "")
                if (cleaned.isNotEmpty()) {
                    val value = cleaned.replace(",", "").toLongOrNull()
                    if (value != null) {
                        return if (value < 1000 && value >= 100) {
                            value * 10
                        } else {
                            value
                        }
                    }
                }
            }
        }
        return null
    }

    private fun selectBestPrice(candidates: List<Pair<Long, String>>, basePrice: Long?): String? {
        if (candidates.isEmpty()) return null
        val sorted = candidates.sortedByDescending { it.first }
        if (basePrice == null) {
            return sorted.first().second
        }
        val expectedTaxIncluded = (basePrice * 1.1).toLong()
        val tolerance = (expectedTaxIncluded * 0.2).toLong()
        for ((value, formatted) in sorted) {
            if (value in (expectedTaxIncluded - tolerance)..(expectedTaxIncluded + tolerance)) {
                return formatted
            }
        }
        for ((value, formatted) in sorted) {
            if (value < basePrice * 10L) {
                return formatted
            }
        }
        return sorted.first().second
    }

    fun extractAllPrices(text: String): List<String> {
        val prices = mutableListOf<String>()
        for (pattern in PRICE_PATTERNS) {
            pattern.findAll(text).forEach { match ->
                val price = match.groupValues[1].replace("，", ",")
                if (price !in prices) {
                    prices.add(price)
                }
            }
        }
        return prices
    }

    fun extractLabeledField(text: String, targetLabels: List<String>, stopLabels: List<String> = allLabels()): String {
        val lines = text.lines().map { it.trim() }
        for ((i, line) in lines.withIndex()) {
            for (label in targetLabels) {
                val idx = line.indexOf(label)
                if (idx < 0) continue
                val afterLabel = line.substring(idx + label.length).trimStart()
                if (afterLabel.isNotEmpty()) {
                    var endIdx = afterLabel.length
                    for (stopLabel in stopLabels) {
                        if (stopLabel in targetLabels) continue
                        val stopIdx = afterLabel.indexOf(stopLabel)
                        if (stopIdx > 0 && stopIdx < endIdx) {
                            endIdx = stopIdx
                        }
                    }
                    val value = afterLabel.substring(0, endIdx).trim()
                    if (value.isNotEmpty()) return value
                }
                val labelsAbove = countConsecutiveLabelsAbove(lines, i)
                var valuesToSkip = labelsAbove
                for (j in (i + 1) until lines.size) {
                    val candidate = lines[j].trim()
                    if (candidate.isBlank()) continue
                    if (isSkipLine(candidate)) continue
                    if (valuesToSkip > 0) {
                        valuesToSkip--
                        continue
                    }
                    return candidate
                }
            }
        }
        return ""
    }

    fun extractProductName(text: String): String {
        val normalized = normalizeFullWidth(text)
        val labeled = extractLabeledField(normalized, PRODUCT_NAME_LABELS)
        if (labeled.isEmpty() || looksLikeGarbage(labeled)) {
            val fallback = extractProductNameFallback(normalized)
            if (fallback.isNotEmpty() && !looksLikeGarbage(fallback)) {
                return fallback
            }
        }
        return labeled
    }

    private fun looksLikeGarbage(s: String): Boolean {
        if (s.length < 2) return true
        val validChars = s.count { c ->
            c.isWhitespace() ||
            c in '\u3040'..'\u309F' ||
            c in '\u30A0'..'\u30FF' ||
            c in '\u4E00'..'\u9FFF' ||
            c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' ||
            c == '-' || c == '/' || c == '.' || c == '(' || c == ')'
        }
        return validChars < s.length * 0.5
    }

    private fun extractProductNameFallback(text: String): String {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        for ((i, line) in lines.withIndex()) {
            if (MAKER_LABELS.any { line.contains(it) }) {
                if (i > 0) {
                    val candidate = lines[i - 1]
                    if (!isSkipLine(candidate) && !isFieldLabel(candidate)) {
                        return candidate
                    }
                }
            }
        }
        return ""
    }

    fun extractMaker(text: String): String {
        val normalized = normalizeFullWidth(text)
        return extractLabeledField(normalized, MAKER_LABELS)
    }

    fun extractModelNumber(text: String): String {
        val normalized = normalizeFullWidth(text)
        return extractLabeledField(normalized, MODEL_LABELS)
    }

    private fun countConsecutiveLabelsAbove(lines: List<String>, i: Int): Int {
        var count = 0
        var j = i - 1
        while (j >= 0) {
            val line = lines[j].trim()
            if (line.isBlank()) {
                j--
                continue
            }
            if (isFieldLabel(line)) {
                count++
                j--
            } else if (SKIP_LINES.any { line.contains(it, ignoreCase = true) } ||
                       SKIP_LINE_PATTERNS.any { it.containsMatchIn(line) }) {
                j--
            } else {
                break
            }
        }
        return count
    }

    private fun isFieldLabel(line: String): Boolean {
        val trimmed = line.trim()
        val allLabelKeywords = PRODUCT_NAME_LABELS + MAKER_LABELS + MODEL_LABELS + NOTES_LABELS
        return allLabelKeywords.any { trimmed == it }
    }

    private fun isSkipLine(line: String): Boolean {
        val trimmed = line.trim()
        if (isFieldLabel(trimmed)) return true
        if (SKIP_LINES.any { trimmed.contains(it, ignoreCase = true) }) return true
        if (SKIP_LINE_PATTERNS.any { it.containsMatchIn(trimmed) }) return true
        return false
    }

    private fun extractBarePrice(lines: List<String>): String {
        val candidates = mutableListOf<Pair<Long, String>>()
        for ((idx, line) in lines.withIndex()) {
            if (line.contains("本体価格")) continue
            if (idx > 0) {
                val prevLine = lines[idx - 1]
                if (prevLine.contains("本体価格") && prevLine.trimEnd().endsWith("¥")) continue
            }
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val corrected = ocrCorrectNumber(trimmed)
            val match = BARE_NUMBER_PATTERN.find(corrected) ?: continue
            val numberStr = match.groupValues[1]
            val digits = numberStr.replace(",", "").replace(".", "")
            val value = digits.toLongOrNull() ?: continue
            if (value < 100) continue
            if (digits.length == 6 && looksLikeDate(digits)) continue
            candidates.add(Pair(value, numberStr))
        }
        val maxCandidate = candidates.maxByOrNull { it.first }?.second ?: ""
        return if (maxCandidate.isNotEmpty()) formatPrice(maxCandidate) else ""
    }

    private fun ocrCorrectNumber(s: String): String {
        var result = s.replace('，', ',')
        val stripped = result.replace(Regex("""[,ー\s-]"""), "")
        val digitCount = stripped.count { it.isDigit() }
        val oCount = stripped.count { it == 'O' || it == 'o' || it == 'Ｏ' }
        if (stripped.isNotEmpty() && digitCount + oCount == stripped.length &&
            oCount <= 2 && digitCount >= 2) {
            result = result.replace('O', '0').replace('o', '0').replace('Ｏ', '0')
        }
        return result
    }

    private fun looksLikeDate(sixDigits: String): Boolean {
        if (sixDigits.length != 6) return false
        val yy = sixDigits.substring(0, 2).toIntOrNull() ?: return false
        val mm = sixDigits.substring(2, 4).toIntOrNull() ?: return false
        val dd = sixDigits.substring(4, 6).toIntOrNull() ?: return false
        return yy in 15..30 && mm in 1..12 && dd in 1..31
    }

    private fun allLabels(): List<String> {
        return PRODUCT_NAME_LABELS + MAKER_LABELS + MODEL_LABELS + NOTES_LABELS +
                listOf("定価", "年式", "保証期間", "製造番号", "商品番号")
    }
}
