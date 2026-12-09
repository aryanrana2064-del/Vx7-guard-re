package com.vx7.callguard.domain.usecase

/** Country calling code from an international (+) number, using public ITU E.164 assignments. */
object CountryCodes {
    private val codes = mapOf(
        "1" to "North American Numbering Plan", "7" to "Russia / Kazakhstan", "20" to "Egypt", "27" to "South Africa",
        "31" to "Netherlands", "33" to "France", "34" to "Spain", "39" to "Italy", "41" to "Switzerland", "44" to "United Kingdom",
        "49" to "Germany", "55" to "Brazil", "60" to "Malaysia", "61" to "Australia", "62" to "Indonesia", "63" to "Philippines",
        "64" to "New Zealand", "65" to "Singapore", "66" to "Thailand", "81" to "Japan", "82" to "South Korea", "86" to "China",
        "90" to "Turkey", "91" to "India", "92" to "Pakistan", "94" to "Sri Lanka", "95" to "Myanmar", "98" to "Iran",
        "234" to "Nigeria", "254" to "Kenya", "852" to "Hong Kong", "880" to "Bangladesh", "965" to "Kuwait",
        "966" to "Saudi Arabia", "968" to "Oman", "971" to "United Arab Emirates", "973" to "Bahrain", "974" to "Qatar",
        "975" to "Bhutan", "977" to "Nepal", "960" to "Maldives", "93" to "Afghanistan"
    )

    /** Returns e.g. "+91 (India)", or null for national-format or unlisted numbers. Never guesses. */
    fun describe(number: String?): String? {
        if (number == null || !number.startsWith("+")) return null
        val digits = number.drop(1).filter { it.isDigit() }
        for (length in 3 downTo 1) {
            if (digits.length > length) {
                val prefix = digits.take(length)
                codes[prefix]?.let { return "+$prefix ($it)" }
            }
        }
        return null
    }
}
