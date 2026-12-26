package com.frostcoregames.gigpay.domain

import java.util.Locale

data class CountryTaxRule(
    val code: String,
    val region: GigRegion,
    val currencyCode: String,
    val currencySymbol: String,
    val useMiles: Boolean,
    val defaultTaxPct: Double,
    val mileageDeductionPerUnit: Double,
    val taxSystemLabel: String,
    val popularPlatforms: List<GigPlatform>
)

object Countries {
    val RULES: List<CountryTaxRule> = listOf(
        CountryTaxRule("PT", GigRegion.EUROPE, "EUR", "€", false, 20.0, 0.36, "Portugal Recibos Verdes / IRS", listOf(GigPlatform.UBER, GigPlatform.BOLT, GigPlatform.GLOVO, GigPlatform.UBER_EATS, GigPlatform.BOLT_FOOD)),
        CountryTaxRule("ES", GigRegion.EUROPE, "EUR", "€", false, 22.0, 0.26, "Spain Autónomo / IRPF", listOf(GigPlatform.GLOVO, GigPlatform.UBER_EATS, GigPlatform.JUST_EAT, GigPlatform.UBER, GigPlatform.BOLT)),
        CountryTaxRule("FR", GigRegion.EUROPE, "EUR", "€", false, 22.0, 0.52, "France Micro-Entrepreneur / URSSAF", listOf(GigPlatform.UBER, GigPlatform.UBER_EATS, GigPlatform.DELIVEROO, GigPlatform.BOLT, GigPlatform.JUST_EAT)),
        CountryTaxRule("DE", GigRegion.EUROPE, "EUR", "€", false, 25.0, 0.30, "Germany Kleinunternehmer / ESt", listOf(GigPlatform.UBER, GigPlatform.WOLT, GigPlatform.UBER_EATS, GigPlatform.BOLT, GigPlatform.AMAZON_FLEX)),
        CountryTaxRule("IT", GigRegion.EUROPE, "EUR", "€", false, 20.0, 0.35, "Italy Regime Forfettario", listOf(GigPlatform.GLOVO, GigPlatform.DELIVEROO, GigPlatform.JUST_EAT, GigPlatform.UBER_EATS)),
        CountryTaxRule("NL", GigRegion.EUROPE, "EUR", "€", false, 24.0, 0.23, "Netherlands ZZP / Belastingdienst", listOf(GigPlatform.UBER, GigPlatform.UBER_EATS, GigPlatform.JUST_EAT, GigPlatform.BOLT)),
        CountryTaxRule("PL", GigRegion.EUROPE, "PLN", "zł", false, 18.0, 1.15, "Poland Ryczałt / JDG", listOf(GigPlatform.BOLT, GigPlatform.UBER, GigPlatform.GLOVO, GigPlatform.WOLT, GigPlatform.UBER_EATS)),
        CountryTaxRule("RO", GigRegion.EUROPE, "RON", "lei", false, 16.0, 1.50, "Romania PFA / SRL", listOf(GigPlatform.BOLT, GigPlatform.UBER, GigPlatform.GLOVO, GigPlatform.BOLT_FOOD, GigPlatform.WOLT)),
        CountryTaxRule("GB", GigRegion.UK, "GBP", "£", true, 20.0, 0.45, "UK HMRC Self-Assessment (45p/mi)", listOf(GigPlatform.UBER, GigPlatform.UBER_EATS, GigPlatform.DELIVEROO, GigPlatform.JUST_EAT, GigPlatform.AMAZON_FLEX, GigPlatform.BOLT)),
        CountryTaxRule("US", GigRegion.USA, "USD", "$", true, 25.0, 0.70, "US IRS 1099 / Schedule C ($0.70/mi)", listOf(GigPlatform.DOORDASH, GigPlatform.UBER, GigPlatform.UBER_EATS, GigPlatform.LYFT, GigPlatform.AMAZON_FLEX)),
        CountryTaxRule("CA", GigRegion.CANADA, "CAD", "C$", false, 22.0, 0.70, "Canada CRA T2125", listOf(GigPlatform.UBER, GigPlatform.UBER_EATS, GigPlatform.DOORDASH, GigPlatform.LYFT, GigPlatform.AMAZON_FLEX)),
        CountryTaxRule("BR", GigRegion.BRAZIL, "BRL", "R$", false, 12.0, 1.20, "Brazil MEI / Carnê-Leão", listOf(GigPlatform.UBER, GigPlatform.NINETY_NINE, GigPlatform.IFOOD, GigPlatform.RAPPI)),
        CountryTaxRule("MX", GigRegion.MEXICO, "MXN", "MX$", false, 15.0, 4.50, "Mexico SAT Plataformas Digitales", listOf(GigPlatform.UBER, GigPlatform.UBER_EATS, GigPlatform.RAPPI, GigPlatform.DOORDASH)),
        CountryTaxRule("AU", GigRegion.AUSTRALIA, "AUD", "A$", false, 22.0, 0.88, "Australia ATO ABN (88c/km)", listOf(GigPlatform.UBER, GigPlatform.UBER_EATS, GigPlatform.DOORDASH, GigPlatform.AMAZON_FLEX)),
        CountryTaxRule("MA", GigRegion.AFRICA, "MAD", "DH", false, 10.0, 2.00, "Morocco Auto-Entrepreneur", listOf(GigPlatform.GLOVO, GigPlatform.UBER, GigPlatform.OTHER)),
        CountryTaxRule("AE", GigRegion.MIDDLE_EAST, "AED", "AED", false, 0.0, 1.50, "UAE Freelance / Delivery", listOf(GigPlatform.UBER, GigPlatform.DELIVEROO, GigPlatform.OTHER))
    )

    fun ruleFor(countryCode: String): CountryTaxRule =
        RULES.firstOrNull { it.code.equals(countryCode, ignoreCase = true) } ?: RULES.first()

    fun symbolFor(currencyCode: String): String =
        RULES.firstOrNull { it.currencyCode.equals(currencyCode, ignoreCase = true) }?.currencySymbol
            ?: when (currencyCode.uppercase(Locale.US)) {
                "USD" -> "$"
                "EUR" -> "€"
                "GBP" -> "£"
                "BRL" -> "R$"
                "MXN" -> "MX$"
                "CAD" -> "C$"
                "AUD" -> "A$"
                "PLN" -> "zł"
                "RON" -> "lei"
                "MAD" -> "DH"
                else -> currencyCode
            }

    fun displayName(code: String, locale: Locale = Locale.getDefault()): String =
        Locale("", code).getDisplayCountry(locale).ifBlank { code }

    fun formatMoney(amount: Double, currencyCode: String, decimals: Int = 2): String {
        val sym = symbolFor(currencyCode)
        val sign = if (amount < 0) "-" else ""
        val absVal = kotlin.math.abs(amount)
        val formatted = String.format(Locale.US, "%.${decimals}f", absVal)
        return "$sign$sym$formatted"
    }

    fun formatDistance(distanceKm: Double, useMiles: Boolean): String {
        return if (useMiles) {
            String.format(Locale.US, "%.1f mi", distanceKm * 0.621371)
        } else {
            String.format(Locale.US, "%.1f km", distanceKm)
        }
    }

    fun distanceUnitLabel(useMiles: Boolean): String = if (useMiles) "mi" else "km"
}
