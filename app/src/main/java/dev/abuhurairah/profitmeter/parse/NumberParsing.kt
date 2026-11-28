package dev.abuhurairah.profitmeter.parse

/** Turns screen text such as "PKR1,200", "~1,6 km" or "850 m" into numbers. Never guesses: returns null. */
object NumberParsing {

    // "1 200" / "1 200" style thousands groups, or a plain run of digits and separators.
    private val AMOUNT = Regex("""\d{1,3}(?:[\s\u00A0\u202F]\d{3})+(?:[.,]\d{1,2})?|\d[\d.,]*""")
    private val DISTANCE = Regex("""(\d[\d.,]*)\s*(km|км|m|м)(?!\p{L})""", RegexOption.IGNORE_CASE)

    /** Money amount. A single "," or "." followed by exactly three digits is a thousands separator ("1,200"). */
    fun parseAmount(text: String?): Double? {
        val m = AMOUNT.find(text ?: return null) ?: return null
        val raw = m.value.replace(Regex("""[\s\u00A0\u202F]"""), "")
        return normalise(raw, threeDigitsMeansThousands = true)
    }

    /** Distance in kilometres. Understands km and m (metres). Decimal comma or point. */
    fun parseDistanceKm(text: String?): Double? {
        val m = DISTANCE.find(text ?: return null) ?: return null
        val value = normalise(m.groupValues[1], threeDigitsMeansThousands = false) ?: return null
        val unit = m.groupValues[2].lowercase()
        val km = if (unit == "m" || unit == "м") value / 1000.0 else value
        return if (km.isFinite() && km >= 0.0) km else null
    }

    /** Parses a number the user typed into the keypad or a text field ("8.2" or "8,2"). */
    fun parseTyped(text: String?): Double? {
        val t = text?.trim().orEmpty()
        if (t.isEmpty()) return null
        val v = normalise(t, threeDigitsMeansThousands = false) ?: return null
        return if (v.isFinite() && v >= 0.0) v else null
    }

    private fun normalise(raw: String, threeDigitsMeansThousands: Boolean): Double? {
        var s = raw.trim().trimEnd('.', ',')
        if (s.isEmpty() || !s.first().isDigit()) return null
        val lastDot = s.lastIndexOf('.')
        val lastComma = s.lastIndexOf(',')
        s = when {
            lastDot >= 0 && lastComma >= 0 -> {
                // Both present: the right-most one is the decimal mark, the other groups thousands.
                val decimalIsDot = lastDot > lastComma
                if (decimalIsDot) s.replace(",", "") else s.replace(".", "").replace(',', '.')
            }
            lastDot >= 0 || lastComma >= 0 -> {
                val sep = if (lastDot >= 0) '.' else ','
                val count = s.count { it == sep }
                val tail = s.substringAfterLast(sep)
                when {
                    count > 1 -> s.replace(sep.toString(), "") // "1,234,567"
                    threeDigitsMeansThousands && tail.length == 3 -> s.replace(sep.toString(), "")
                    else -> s.replace(sep, '.')
                }
            }
            else -> s
        }
        return s.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}
