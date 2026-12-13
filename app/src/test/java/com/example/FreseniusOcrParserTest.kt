package com.example

import com.example.ocr.FreseniusOcrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FreseniusOcrParserTest {
    @Test
    fun parseFresenius4008SScreen_extractsKeyMetrics() {
        val readout = FreseniusOcrParser.parseDialysisMachineText(
            FreseniusOcrParser.sampleFreseniusScreenText
        )
        assertEquals("Fresenius 4008S", readout.machineModel)
        assertEquals(320, readout.bloodFlowQb)
        assertEquals(500, readout.dialysateFlowQd)
        assertEquals(2400, readout.ufGoalMl)
        assertEquals(1650, readout.ufRemovedMl)
        assertEquals(600, readout.ufRateMlHr)
        assertEquals(-145, readout.arterialPressure)
        assertEquals(138, readout.venousPressure)
        assertEquals(92, readout.tmpPressure)
        assertEquals(13.8, readout.conductivityMsCm ?: 0.0, 0.01)
        assertEquals(36.5, readout.temperatureC ?: 0.0, 0.01)
        assertEquals(1.38, readout.ktv ?: 0.0, 0.01)
        assertEquals(75, readout.durationMinutes)
        assertEquals(134, readout.systolicBp)
        assertEquals(82, readout.diastolicBp)
        assertTrue(readout.detectedMetricsCount >= 10)
    }

    @Test
    fun parseLabSlipText_extractsRenalValues() {
        val raw = """
            S. Creatinine: 6.4 mg/dL
            Potassium: 5.1 mEq/L
            Sodium: 138 mEq/L
            Hb: 10.2 g/dL
            Urea: 112 mg/dL
            eGFR: 9
        """.trimIndent()
        val parsed = FreseniusOcrParser.parseLabSlipText(raw)
        assertEquals(6.4, parsed.creatinineMgDl ?: 0.0, 0.01)
        assertEquals(5.1, parsed.potassiumMeqL ?: 0.0, 0.01)
        assertEquals(138.0, parsed.sodiumMeqL ?: 0.0, 0.01)
        assertEquals(10.2, parsed.hemoglobinGDl ?: 0.0, 0.01)
        assertEquals(112.0, parsed.ureaMgDl ?: 0.0, 0.01)
        assertEquals(9.0, parsed.egfr ?: 0.0, 0.01)
    }
}
