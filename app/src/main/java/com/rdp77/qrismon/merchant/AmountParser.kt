package io.github.suriyadi15.qrishook.merchant

object AmountParser {
    val DEFAULT_PATTERNS = listOf(
        """(?i)\bRp\.?\s?([0-9][0-9.,]*)""",
        """(?i)\bIDR\s?([0-9][0-9.,]*)""",
        """(?i)\bsebesar\s+([0-9][0-9.,]*)""",
    )

    // Trailing separator + exactly 2 digits is a decimal part (Rp10.000,00 / IDR 10,000.00), not thousands.
    private val decimalSuffix = Regex("""[.,][0-9]{2}$""")

    fun parse(text: String, patterns: List<String>): Long? {
        for (pattern in patterns) {
            val match = Regex(pattern).find(text) ?: continue
            val amount = normalize(match.groupValues.getOrNull(1).orEmpty())
            if (amount != null) return amount
        }
        return null
    }

    /** Rupiah string to whole rupiah, or null if not a positive amount. */
    fun normalize(raw: String): Long? {
        val trimmed = raw.trimEnd('.', ',')
        return trimmed
            .replace(decimalSuffix, "")
            .filter { it.isDigit() }
            .toLongOrNull()
            ?.takeIf { it > 0 }
    }
}
