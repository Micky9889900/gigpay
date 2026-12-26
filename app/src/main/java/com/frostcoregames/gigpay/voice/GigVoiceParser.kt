package com.frostcoregames.gigpay.voice

import com.frostcoregames.gigpay.domain.GigPlatform
import java.util.Locale

data class ParsedVoiceShift(
    val platform: GigPlatform?,
    val baseFare: Double?,
    val tips: Double?,
    val distanceKm: Double?,
    val durationHours: Double?
)

object GigVoiceParser {
    private val tipRegex = Regex("""(\d+(?:[.,]\d+)?)\s*(?:tips?|pourboires?|gorjetas?|propinas?)""", RegexOption.IGNORE_CASE)
    private val distRegex = Regex("""(\d+(?:[.,]\d+)?)\s*(?:km|kilometers?|kilometres?|miles?|mi)\b""", RegexOption.IGNORE_CASE)
    private val hoursRegex = Regex("""(\d+(?:[.,]\d+)?)\s*(?:h|hr|hrs|hours?|heures?|horas?)\b""", RegexOption.IGNORE_CASE)
    private val moneyRegex = Regex("""(\d+(?:[.,]\d+)?)\s*(?:€|\$|£|eur|euros?|usd|dollars?|gbp|pounds?|brl|reais?)""", RegexOption.IGNORE_CASE)
    private val plainNumberRegex = Regex("""\b(\d+(?:[.,]\d+)?)\b""")

    fun parse(spoken: String): ParsedVoiceShift {
        val text = spoken.trim()
        val lower = text.lowercase(Locale.US)
        val platform = detectPlatform(lower)

        val tips = tipRegex.find(text)?.groupValues?.get(1)?.toDoubleClean()
        val distMatch = distRegex.find(text)
        val rawDist = distMatch?.groupValues?.get(1)?.toDoubleClean()
        val distKm = if (rawDist != null && distMatch.value.lowercase(Locale.US).contains("mi")) {
            rawDist / 0.621371
        } else rawDist

        val hours = hoursRegex.find(text)?.groupValues?.get(1)?.toDoubleClean()
        val explicitMoney = moneyRegex.find(text)?.groupValues?.get(1)?.toDoubleClean()

        val baseFare = explicitMoney ?: run {
            val cleaned = text
                .replace(tipRegex, " ")
                .replace(distRegex, " ")
                .replace(hoursRegex, " ")
                .replace("99", " ")
            plainNumberRegex.find(cleaned)?.groupValues?.get(1)?.toDoubleClean()
        }

        return ParsedVoiceShift(
            platform = platform,
            baseFare = baseFare,
            tips = tips,
            distanceKm = distKm,
            durationHours = hours
        )
    }

    private fun detectPlatform(lower: String): GigPlatform? = when {
        "uber eats" in lower || "ubereats" in lower -> GigPlatform.UBER_EATS
        "bolt food" in lower -> GigPlatform.BOLT_FOOD
        "uber" in lower -> GigPlatform.UBER
        "bolt" in lower -> GigPlatform.BOLT
        "glovo" in lower -> GigPlatform.GLOVO
        "doordash" in lower || "door dash" in lower -> GigPlatform.DOORDASH
        "wolt" in lower -> GigPlatform.WOLT
        "just eat" in lower || "justeat" in lower -> GigPlatform.JUST_EAT
        "deliveroo" in lower -> GigPlatform.DELIVEROO
        "lyft" in lower -> GigPlatform.LYFT
        "amazon" in lower || "flex" in lower -> GigPlatform.AMAZON_FLEX
        "ifood" in lower -> GigPlatform.IFOOD
        "rappi" in lower -> GigPlatform.RAPPI
        "99" in lower -> GigPlatform.NINETY_NINE
        else -> null
    }

    private fun String.toDoubleClean(): Double? = replace(',', '.').toDoubleOrNull()
}
