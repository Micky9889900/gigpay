package com.frostcoregames.gigpay.voice

import com.frostcoregames.gigpay.domain.GigPlatform
import org.junit.Assert.*
import org.junit.Test

class GigVoiceParserTest {
    @Test
    fun parsesMultiLanguageVoiceNotesAccurately() {
        val r1 = GigVoiceParser.parse("Uber Eats 54.50 euros 11 tips 32 km 3.5 hours")
        assertEquals(GigPlatform.UBER_EATS, r1.platform)
        assertEquals(54.50, r1.baseFare!!, 0.01)
        assertEquals(11.0, r1.tips!!, 0.01)
        assertEquals(32.0, r1.distanceKm!!, 0.01)
        assertEquals(3.5, r1.durationHours!!, 0.01)

        val r2 = GigVoiceParser.parse("Glovo 38 6 gorjetas 18 km 2h")
        assertEquals(GigPlatform.GLOVO, r2.platform)
        assertEquals(38.0, r2.baseFare!!, 0.01)
        assertEquals(6.0, r2.tips!!, 0.01)
        assertEquals(18.0, r2.distanceKm!!, 0.01)
        assertEquals(2.0, r2.durationHours!!, 0.01)
    }
}
