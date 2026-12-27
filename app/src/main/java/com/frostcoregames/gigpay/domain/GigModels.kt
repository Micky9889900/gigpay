package com.frostcoregames.gigpay.domain

import java.util.UUID

enum class ThemePreference { DARK, LIGHT, SYSTEM }

enum class GigPlatform(
    private val originalDisplayName: String,
    val shortTag: String,
    val colorHex: Long,
    val defaultCommissionPct: Double
) {
    UBER("Uber", "UBR", 0xFF39FF14, 25.0),
    UBER_EATS("Uber Eats", "UE", 0xFF7CFC00, 0.0),
    BOLT("Bolt", "BLT", 0xFFB8F500, 20.0),
    BOLT_FOOD("Bolt Food", "BF", 0xFF4CD964, 0.0),
    GLOVO("Glovo", "GLV", 0xFFFFC244, 0.0),
    DOORDASH("DoorDash", "DD", 0xFFFF3008, 0.0),
    WOLT("Wolt", "WLT", 0xFFFFE14D, 0.0),
    JUST_EAT("Just Eat", "JE", 0xFFFF8000, 0.0),
    DELIVEROO("Deliveroo", "DLV", 0xFFA6E22E, 0.0),
    LYFT("Lyft", "LFT", 0xFFFFD180, 25.0),
    AMAZON_FLEX("Amazon Flex", "AFX", 0xFFFF9900, 0.0),
    IFOOD("iFood", "IFD", 0xFFEA1D2C, 0.0),
    NINETY_NINE("99", "99", 0xFFFFD100, 20.0),
    RAPPI("Rappi", "RPI", 0xFFFF441F, 0.0),
    OTHER("Other", "OTH", 0xFF94A3B8, 0.0);

    val displayName: String get() = screenshotNames[this] ?: originalDisplayName

    companion object {
        // Set only by screenshot tests; normal app usage always shows the original names.
        internal var screenshotNames: Map<GigPlatform, String> = emptyMap()


        fun fromName(name: String): GigPlatform = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

enum class VehicleType(
    val defaultConsumptionPer100: Double,
    val defaultWearPerKm: Double,
    val defaultDailyFixedCost: Double
) {
    CAR(7.2, 0.12, 8.0),
    SCOOTER_MOTO(3.1, 0.05, 3.5),
    EBIKE_BIKE(0.5, 0.02, 1.0),
    VAN(10.5, 0.18, 12.0);

    companion object {
        fun fromName(name: String): VehicleType = entries.firstOrNull { it.name == name } ?: CAR
    }
}

enum class FuelType(val defaultPricePerUnit: Double, val unitLabel: String) {
    PETROL(1.70, "L"),
    DIESEL(1.58, "L"),
    HYBRID(1.70, "L"),
    ELECTRIC(0.28, "kWh"),
    LPG(0.95, "L"),
    HUMAN(0.0, "");

    companion object {
        fun fromName(name: String): FuelType = entries.firstOrNull { it.name == name } ?: PETROL
    }
}

enum class GigRegion {
    EUROPE, UK, USA, CANADA, BRAZIL, MEXICO, LATIN_AMERICA, MIDDLE_EAST, AFRICA, AUSTRALIA, OTHER;

    companion object {
        fun fromName(name: String): GigRegion = entries.firstOrNull { it.name == name } ?: EUROPE
    }
}

enum class ExpenseCategory {
    FUEL, MAINTENANCE, INSURANCE, PARKING_TOLLS, EQUIPMENT, OTHER;

    companion object {
        fun fromName(name: String): ExpenseCategory = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

data class GigShift(
    val id: String = UUID.randomUUID().toString(),
    val platform: GigPlatform = GigPlatform.UBER,
    val startEpochMillis: Long = System.currentTimeMillis() - 3 * 3600_000L,
    val endEpochMillis: Long = System.currentTimeMillis(),
    val baseFare: Double = 0.0,
    val tips: Double = 0.0,
    val bonuses: Double = 0.0,
    val ordersCount: Int = 1,
    val distanceKm: Double = 0.0,
    val odometerStart: Double? = null,
    val odometerEnd: Double? = null,
    val fuelExpenseOverride: Double? = null,
    val otherExpense: Double = 0.0,
    val platformFeePctOverride: Double? = null,
    val notes: String = ""
) {
    val durationHours: Double
        get() = ((endEpochMillis - startEpochMillis).coerceAtLeast(60_000L)) / 3_600_000.0

    val effectiveDistanceKm: Double
        get() = when {
            odometerStart != null && odometerEnd != null && odometerEnd > odometerStart -> odometerEnd - odometerStart
            else -> distanceKm.coerceAtLeast(0.0)
        }
}

data class GigExpense(
    val id: String = UUID.randomUUID().toString(),
    val epochMillis: Long = System.currentTimeMillis(),
    val category: ExpenseCategory = ExpenseCategory.FUEL,
    val amount: Double = 0.0,
    val units: Double = 0.0,
    val note: String = ""
)

data class ActiveSession(
    val startEpochMillis: Long,
    val platform: GigPlatform,
    val startOdometer: Double? = null,
    val runningOrders: Int = 0,
    val runningBase: Double = 0.0,
    val runningTips: Double = 0.0
)

data class DriverProfile(
    val setupDone: Boolean = false,
    val ageConfirmed18: Boolean = false,
    val languageTag: String = "",
    val countryCode: String = "PT",
    val region: GigRegion = GigRegion.EUROPE,
    val currencyCode: String = "EUR",
    val useMiles: Boolean = false,
    val vehicleType: VehicleType = VehicleType.EBIKE_BIKE,
    val fuelType: FuelType = FuelType.HUMAN,
    val consumptionPer100: Double = 0.0,
    val fuelPricePerUnit: Double = 0.0,
    val wearPerKm: Double = 0.02,
    val dailyFixedCost: Double = 1.0,
    val defaultCommissionPct: Double = 0.0,
    val targetHourlyNet: Double = 16.0,
    val dailyProfitGoal: Double = 100.0,
    val weeklyProfitGoal: Double = 600.0,
    val taxSetAsidePct: Double = 20.0,
    val selectedPlatforms: List<GigPlatform> = listOf(GigPlatform.UBER_EATS, GigPlatform.GLOVO, GigPlatform.BOLT_FOOD),
    val themePreference: ThemePreference = ThemePreference.DARK,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 21,
    val dailyReminderMinute: Int = 0,
    val goalReachedAlertEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean = true,
    val streakReminderEnabled: Boolean = true,
    val lastOdometer: Double? = null,
    val offersJudgedCount: Int = 0
)

data class GigAppState(
    val schemaVersion: Int = 1,
    val profile: DriverProfile = DriverProfile(),
    val shifts: List<GigShift> = emptyList(),
    val expenses: List<GigExpense> = emptyList(),
    val activeSession: ActiveSession? = null,
    val pdfUnlockUntilMs: Long = 0L
)
