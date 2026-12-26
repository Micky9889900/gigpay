package com.frostcoregames.gigpay.data

import com.frostcoregames.gigpay.domain.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class GigRepositoryTest {
    @Test
    fun roundTripSaveLoadAndBackupRecoveryWork() {
        val dir = File.createTempFile("gigpay_repo_test", "").apply {
            delete()
            mkdirs()
        }
        try {
            val repo = GigRepository(dir)
            val original = GigAppState(
                profile = DriverProfile(
                    setupDone = true,
                    ageConfirmed18 = true,
                    countryCode = "BR",
                    currencyCode = "BRL",
                    taxSetAsidePct = 12.0,
                    selectedPlatforms = listOf(GigPlatform.IFOOD, GigPlatform.UBER, GigPlatform.NINETY_NINE),
                    lastOdometer = 54321.0
                ),
                shifts = listOf(
                    GigShift(id = "s1", platform = GigPlatform.IFOOD, baseFare = 120.0, tips = 25.0, odometerStart = 54280.0, odometerEnd = 54321.0)
                ),
                expenses = listOf(
                    GigExpense(id = "e1", category = ExpenseCategory.FUEL, amount = 45.0, note = "Shell")
                )
            )
            repo.save(original)
            val loaded = repo.load()
            assertEquals("BR", loaded.profile.countryCode)
            assertEquals("BRL", loaded.profile.currencyCode)
            assertEquals(1, loaded.shifts.size)
            assertEquals(41.0, loaded.shifts[0].effectiveDistanceKm, 0.01)
            assertEquals(1, loaded.expenses.size)

            // Save twice so backup exists, then corrupt main file and verify backup recovery
            repo.save(original)
            File(dir, "gigpay_state.json").writeText("{corrupted json")
            val recovered = repo.load()
            assertEquals("BR", recovered.profile.countryCode)
            assertEquals(1, recovered.shifts.size)
        } finally {
            dir.deleteRecursively()
        }
    }
}
