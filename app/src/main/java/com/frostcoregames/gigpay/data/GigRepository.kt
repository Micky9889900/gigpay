package com.frostcoregames.gigpay.data

import android.content.Context
import com.frostcoregames.gigpay.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class GigRepository(private val filesDir: File) {
    constructor(context: Context) : this(context.filesDir)

    private val mainFile = File(filesDir, "gigpay_state.json")
    private val backupFile = File(filesDir, "gigpay_state.bak")
    private val tmpFile = File(filesDir, "gigpay_state.tmp")

    fun load(): GigAppState {
        val candidates = listOf(mainFile, backupFile)
        for (f in candidates) {
            if (!f.exists()) continue
            runCatching {
                val json = f.readText(Charsets.UTF_8)
                return fromJson(json)
            }
        }
        return GigAppState()
    }

    fun save(state: GigAppState) {
        filesDir.mkdirs()
        val payload = toJson(state)
        tmpFile.writeText(payload, Charsets.UTF_8)
        if (mainFile.exists()) {
            runCatching { mainFile.copyTo(backupFile, overwrite = true) }
        }
        if (!tmpFile.renameTo(mainFile)) {
            mainFile.writeText(payload, Charsets.UTF_8)
        }
    }

    companion object {
        fun toJson(state: GigAppState): String {
            val root = JSONObject()
            root.put("schemaVersion", state.schemaVersion)
            root.put("pdfUnlockUntilMs", state.pdfUnlockUntilMs)

            val p = state.profile
            val pObj = JSONObject().apply {
                put("setupDone", p.setupDone)
                put("ageConfirmed18", p.ageConfirmed18)
                put("languageTag", p.languageTag)
                put("countryCode", p.countryCode)
                put("region", p.region.name)
                put("currencyCode", p.currencyCode)
                put("useMiles", p.useMiles)
                put("vehicleType", p.vehicleType.name)
                put("fuelType", p.fuelType.name)
                put("consumptionPer100", p.consumptionPer100)
                put("fuelPricePerUnit", p.fuelPricePerUnit)
                put("wearPerKm", p.wearPerKm)
                put("dailyFixedCost", p.dailyFixedCost)
                put("defaultCommissionPct", p.defaultCommissionPct)
                put("targetHourlyNet", p.targetHourlyNet)
                put("dailyProfitGoal", p.dailyProfitGoal)
                put("weeklyProfitGoal", p.weeklyProfitGoal)
                put("taxSetAsidePct", p.taxSetAsidePct)
                put("selectedPlatforms", JSONArray(p.selectedPlatforms.map { it.name }))
                put("themePreference", p.themePreference.name)
                put("dailyReminderEnabled", p.dailyReminderEnabled)
                put("dailyReminderHour", p.dailyReminderHour)
                put("dailyReminderMinute", p.dailyReminderMinute)
                put("goalReachedAlertEnabled", p.goalReachedAlertEnabled)
                put("weeklySummaryEnabled", p.weeklySummaryEnabled)
                put("streakReminderEnabled", p.streakReminderEnabled)
                p.lastOdometer?.let { put("lastOdometer", it) }
                put("offersJudgedCount", p.offersJudgedCount)
            }
            root.put("profile", pObj)

            val shiftsArr = JSONArray()
            for (s in state.shifts) {
                shiftsArr.put(JSONObject().apply {
                    put("id", s.id)
                    put("platform", s.platform.name)
                    put("startEpochMillis", s.startEpochMillis)
                    put("endEpochMillis", s.endEpochMillis)
                    put("baseFare", s.baseFare)
                    put("tips", s.tips)
                    put("bonuses", s.bonuses)
                    put("ordersCount", s.ordersCount)
                    put("distanceKm", s.distanceKm)
                    s.odometerStart?.let { put("odometerStart", it) }
                    s.odometerEnd?.let { put("odometerEnd", it) }
                    s.fuelExpenseOverride?.let { put("fuelExpenseOverride", it) }
                    put("otherExpense", s.otherExpense)
                    s.platformFeePctOverride?.let { put("platformFeePctOverride", it) }
                    put("notes", s.notes)
                })
            }
            root.put("shifts", shiftsArr)

            val expArr = JSONArray()
            for (e in state.expenses) {
                expArr.put(JSONObject().apply {
                    put("id", e.id)
                    put("epochMillis", e.epochMillis)
                    put("category", e.category.name)
                    put("amount", e.amount)
                    put("units", e.units)
                    put("note", e.note)
                })
            }
            root.put("expenses", expArr)

            state.activeSession?.let { a ->
                root.put("activeSession", JSONObject().apply {
                    put("startEpochMillis", a.startEpochMillis)
                    put("platform", a.platform.name)
                    a.startOdometer?.let { put("startOdometer", it) }
                    put("runningOrders", a.runningOrders)
                    put("runningBase", a.runningBase)
                    put("runningTips", a.runningTips)
                })
            }

            return root.toString()
        }

        fun fromJson(raw: String): GigAppState {
            val root = JSONObject(raw)
            val pObj = root.optJSONObject("profile") ?: JSONObject()
            val platArr = pObj.optJSONArray("selectedPlatforms")
            val platforms = if (platArr != null && platArr.length() > 0) {
                (0 until platArr.length()).map { GigPlatform.fromName(platArr.optString(it)) }
            } else {
                listOf(GigPlatform.UBER, GigPlatform.BOLT, GigPlatform.GLOVO)
            }

            val profile = DriverProfile(
                setupDone = pObj.optBoolean("setupDone", false),
                ageConfirmed18 = pObj.optBoolean("ageConfirmed18", false),
                languageTag = pObj.optString("languageTag", ""),
                countryCode = pObj.optString("countryCode", "PT"),
                region = GigRegion.fromName(pObj.optString("region", "EUROPE")),
                currencyCode = pObj.optString("currencyCode", "EUR"),
                useMiles = pObj.optBoolean("useMiles", false),
                vehicleType = VehicleType.fromName(pObj.optString("vehicleType", "CAR")),
                fuelType = FuelType.fromName(pObj.optString("fuelType", "PETROL")),
                consumptionPer100 = pObj.optDouble("consumptionPer100", 7.2),
                fuelPricePerUnit = pObj.optDouble("fuelPricePerUnit", 1.70),
                wearPerKm = pObj.optDouble("wearPerKm", 0.12),
                dailyFixedCost = pObj.optDouble("dailyFixedCost", 8.0),
                defaultCommissionPct = pObj.optDouble("defaultCommissionPct", 0.0),
                targetHourlyNet = pObj.optDouble("targetHourlyNet", 16.0),
                dailyProfitGoal = pObj.optDouble("dailyProfitGoal", 100.0),
                weeklyProfitGoal = pObj.optDouble("weeklyProfitGoal", 600.0),
                taxSetAsidePct = pObj.optDouble("taxSetAsidePct", 20.0),
                selectedPlatforms = platforms,
                themePreference = runCatching { ThemePreference.valueOf(pObj.optString("themePreference", "DARK")) }.getOrDefault(ThemePreference.DARK),
                dailyReminderEnabled = pObj.optBoolean("dailyReminderEnabled", true),
                dailyReminderHour = pObj.optInt("dailyReminderHour", 21),
                dailyReminderMinute = pObj.optInt("dailyReminderMinute", 0),
                goalReachedAlertEnabled = pObj.optBoolean("goalReachedAlertEnabled", true),
                weeklySummaryEnabled = pObj.optBoolean("weeklySummaryEnabled", true),
                streakReminderEnabled = pObj.optBoolean("streakReminderEnabled", true),
                lastOdometer = if (pObj.has("lastOdometer")) pObj.optDouble("lastOdometer") else null,
                offersJudgedCount = pObj.optInt("offersJudgedCount", 0)
            )

            val shifts = mutableListOf<GigShift>()
            val sArr = root.optJSONArray("shifts")
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val o = sArr.optJSONObject(i) ?: continue
                    shifts.add(GigShift(
                        id = o.optString("id"),
                        platform = GigPlatform.fromName(o.optString("platform")),
                        startEpochMillis = o.optLong("startEpochMillis"),
                        endEpochMillis = o.optLong("endEpochMillis"),
                        baseFare = o.optDouble("baseFare", 0.0),
                        tips = o.optDouble("tips", 0.0),
                        bonuses = o.optDouble("bonuses", 0.0),
                        ordersCount = o.optInt("ordersCount", 1),
                        distanceKm = o.optDouble("distanceKm", 0.0),
                        odometerStart = if (o.has("odometerStart")) o.optDouble("odometerStart") else null,
                        odometerEnd = if (o.has("odometerEnd")) o.optDouble("odometerEnd") else null,
                        fuelExpenseOverride = if (o.has("fuelExpenseOverride")) o.optDouble("fuelExpenseOverride") else null,
                        otherExpense = o.optDouble("otherExpense", 0.0),
                        platformFeePctOverride = if (o.has("platformFeePctOverride")) o.optDouble("platformFeePctOverride") else null,
                        notes = o.optString("notes", "")
                    ))
                }
            }

            val expenses = mutableListOf<GigExpense>()
            val eArr = root.optJSONArray("expenses")
            if (eArr != null) {
                for (i in 0 until eArr.length()) {
                    val o = eArr.optJSONObject(i) ?: continue
                    expenses.add(GigExpense(
                        id = o.optString("id"),
                        epochMillis = o.optLong("epochMillis"),
                        category = ExpenseCategory.fromName(o.optString("category")),
                        amount = o.optDouble("amount", 0.0),
                        units = o.optDouble("units", 0.0),
                        note = o.optString("note", "")
                    ))
                }
            }

            val active = root.optJSONObject("activeSession")?.let { a ->
                ActiveSession(
                    startEpochMillis = a.optLong("startEpochMillis"),
                    platform = GigPlatform.fromName(a.optString("platform")),
                    startOdometer = if (a.has("startOdometer")) a.optDouble("startOdometer") else null,
                    runningOrders = a.optInt("runningOrders", 0),
                    runningBase = a.optDouble("runningBase", 0.0),
                    runningTips = a.optDouble("runningTips", 0.0)
                )
            }

            return GigAppState(
                schemaVersion = root.optInt("schemaVersion", 1),
                profile = profile,
                shifts = shifts,
                expenses = expenses,
                activeSession = active,
                pdfUnlockUntilMs = root.optLong("pdfUnlockUntilMs", 0L)
            )
        }
    }
}
