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
    fun parseNoisyStackedLcdScreen_normalizesDigitsAndMultilineLabels() {
        val noisyText = """
            Fresenius 5008S CorDiax
            BFR
            3O0 mL/min
            D.Flow
            50O
            Target UF
            2,15 L
            UF Achieved
            1.2O L
            UFR
            0.55 L/h
            Art Press
            -l52
            Ven Press
            148
            T.M.P.
            88
            spKt/V
            1.42
            Rem Time
            02:10
            NIBP 128/78
        """.trimIndent()

        val readout = FreseniusOcrParser.parseDialysisMachineText(noisyText)
        assertEquals("Fresenius 5008S CorDiax", readout.machineModel)
        assertEquals(300, readout.bloodFlowQb)
        assertEquals(500, readout.dialysateFlowQd)
        assertEquals(2150, readout.ufGoalMl)
        assertEquals(1200, readout.ufRemovedMl)
        assertEquals(550, readout.ufRateMlHr)
        assertEquals(-152, readout.arterialPressure)
        assertEquals(148, readout.venousPressure)
        assertEquals(88, readout.tmpPressure)
        assertEquals(1.42, readout.ktv ?: 0.0, 0.01)
        assertEquals(130, readout.durationMinutes)
        assertEquals(128, readout.systolicBp)
        assertEquals(78, readout.diastolicBp)
    }

    @Test
    fun mergeDialysisReadouts_preservesStrongestFieldsAcrossFrames() {
        val frame1 = FreseniusOcrParser.parseDialysisMachineText("Fresenius 4008S\nQb: 320\nART: -140")
        val frame2 = FreseniusOcrParser.parseDialysisMachineText("UF Goal: 2.0 L\nVEN: 135\nKt/V: 1.32")

        val merged = FreseniusOcrParser.mergeDialysisReadouts(frame1, frame2)
        assertEquals("Fresenius 4008S", merged.machineModel)
        assertEquals(320, merged.bloodFlowQb)
        assertEquals(-140, merged.arterialPressure)
        assertEquals(2000, merged.ufGoalMl)
        assertEquals(135, merged.venousPressure)
        assertEquals(1.32, merged.ktv ?: 0.0, 0.01)
        assertEquals(5, merged.detectedMetricsCount)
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
