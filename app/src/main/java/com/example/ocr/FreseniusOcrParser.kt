package com.example.ocr

data class ParsedDialysisReadout(
    val machineModel: String = "Fresenius Hemodialysis",
    val bloodFlowQb: Int? = null,
    val dialysateFlowQd: Int? = null,
    val ufGoalMl: Int? = null,
    val ufRemovedMl: Int? = null,
    val ufRateMlHr: Int? = null,
    val arterialPressure: Int? = null,
    val venousPressure: Int? = null,
    val tmpPressure: Int? = null,
    val conductivityMsCm: Double? = null,
    val temperatureC: Double? = null,
    val ktv: Double? = null,
    val durationMinutes: Int? = null,
    val systolicBp: Int? = null,
    val diastolicBp: Int? = null,
    val detectedMetricsCount: Int = 0,
    val rawText: String = "",
)

data class ParsedLabReadout(
    val creatinineMgDl: Double? = null,
    val potassiumMeqL: Double? = null,
    val sodiumMeqL: Double? = null,
    val hemoglobinGDl: Double? = null,
    val ureaMgDl: Double? = null,
    val calciumMgDl: Double? = null,
    val phosphorusMgDl: Double? = null,
    val albuminGDl: Double? = null,
    val egfr: Double? = null,
    val detectedCount: Int = 0,
)

object FreseniusOcrParser {
    fun parseDialysisMachineText(rawText: String): ParsedDialysisReadout {
        val normalized = rawText
            .replace("\r", "\n")
            .replace("O", "0", ignoreCase = false) // helpful only when near digits? Wait: keep original for labels!
        val text = rawText.replace("\r", "\n")

        val model = when {
            Regex("5008\\s*S|CorDiax", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius 5008S CorDiax"
            Regex("5008", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius 5008"
            Regex("4008\\s*S", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius 4008S"
            Regex("4008", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius 4008"
            Regex("Fresenius|FMC", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius Hemodialysis"
            Regex("Nipro|Surdial", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Nipro Surdial"
            Regex("B\\.?\\s*Braun|Dialog", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "B. Braun Dialog+"
            else -> "Dialysis Machine (OCR)"
        }

        val qb = extractInt(
            text,
            listOf(
                """(?:Qb|Q[_\s-]?B|Blood\s*Flow|BFR)\s*[:=]?\s*(\d{2,3})""",
                """(\d{2,3})\s*m[lL]/min"""
            )
        )?.takeIf { it in 50..600 }

        val qd = extractInt(
            text,
            listOf(
                """(?:Qd|Q[_\s-]?D|Dialysate\s*Flow|DFR)\s*[:=]?\s*(\d{3,4})"""
            )
        )?.takeIf { it in 200..1200 }

        val ufGoalMl = extractVolumeMl(
            text,
            listOf(
                """(?:UF\s*Goal|Target\s*UF|UF[-\s]*Target|Goal\s*UF)\s*[:=]?\s*(\d+(?:[.,]\d+)?)\s*(L|ml|mL)?""",
            )
        )

        val ufRemovedMl = extractVolumeMl(
            text,
            listOf(
                """(?:UF\s*Vol(?:ume)?|UF\s*Removed|Cum\.?\s*UF|Actual\s*UF|Removed)\s*[:=]?\s*(\d+(?:[.,]\d+)?)\s*(L|ml|mL)?""",
            )
        )

        val ufRate = extractInt(
            text,
            listOf(
                """(?:UF\s*Rate|UFR|Rate)\s*[:=]?\s*(\d{2,4})\s*(?:m[lL]/h|L/h)?"""
            )
        )?.takeIf { it in 0..4000 }

        val art = extractSignedInt(
            text,
            listOf(
                """(?:ART(?:erial)?(?:\s*Press(?:ure)?)?|AP)\s*[:=]?\s*(-?\d{1,3})"""
            )
        )?.takeIf { it in -450..300 }

        val ven = extractSignedInt(
            text,
            listOf(
                """(?:VEN(?:ous)?(?:\s*Press(?:ure)?)?|VP)\s*[:=]?\s*(-?\d{1,3})"""
            )
        )?.takeIf { it in -50..450 }

        val tmp = extractSignedInt(
            text,
            listOf(
                """(?:TMP)\s*[:=]?\s*(-?\d{1,3})"""
            )
        )?.takeIf { it in -100..500 }

        val cond = extractDouble(
            text,
            listOf(
                """(?:Cond(?:uctivity)?)\s*[:=]?\s*(\d{1,2}[.,]\d{1,2})""",
                """(\d{2}[.,]\d{1,2})\s*mS/cm"""
            )
        )?.takeIf { it in 10.0..18.0 }

        val temp = extractDouble(
            text,
            listOf(
                """(?:Temp(?:erature)?)\s*[:=]?\s*(\d{2}[.,]\d{1,2})""",
                """(\d{2}[.,]\d)\s*°?\s*C"""
            )
        )?.takeIf { it in 33.0..40.0 }

        val ktv = extractDouble(
            text,
            listOf(
                """(?:e?Kt/V|OCM\s*Kt/V)\s*[:=]?\s*(\d[.,]\d{1,2})"""
            )
        )?.takeIf { it in 0.2..3.5 }

        val durationMin = extractDurationMinutes(text)

        val bpMatch = Regex("""(?:BP|NIBP|Sys/Dia)?\s*[:=]?\s*(\d{2,3})\s*/\s*(\d{2,3})""")
            .find(text)
        val sys = bpMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 60..260 }
        val dia = bpMatch?.groupValues?.getOrNull(2)?.toIntOrNull()?.takeIf { it in 30..160 }

        val count = listOfNotNull(
            qb, qd, ufGoalMl, ufRemovedMl, ufRate, art, ven, tmp, cond, temp, ktv, durationMin, sys
        ).size

        return ParsedDialysisReadout(
            machineModel = model,
            bloodFlowQb = qb,
            dialysateFlowQd = qd,
            ufGoalMl = ufGoalMl,
            ufRemovedMl = ufRemovedMl,
            ufRateMlHr = ufRate,
            arterialPressure = art,
            venousPressure = ven,
            tmpPressure = tmp,
            conductivityMsCm = cond,
            temperatureC = temp,
            ktv = ktv,
            durationMinutes = durationMin,
            systolicBp = sys,
            diastolicBp = dia,
            detectedMetricsCount = count,
            rawText = text.trim(),
        )
    }

    fun parseLabSlipText(rawText: String): ParsedLabReadout {
        val cr = extractDouble(rawText, listOf("""(?:Creatinine|S\.?\s*Creatinine|Cr)\s*[:=]?\s*(\d{1,2}[.,]\d{1,2})"""))
        val k = extractDouble(rawText, listOf("""(?:Potassium|K\+?)\s*[:=]?\s*(\d[.,]\d{1,2})"""))
        val na = extractDouble(rawText, listOf("""(?:Sodium|Na\+?)\s*[:=]?\s*(\d{3}(?:[.,]\d)?)"""))
        val hb = extractDouble(rawText, listOf("""(?:Hemoglobin|Haemoglobin|Hb|HGB)\s*[:=]?\s*(\d{1,2}[.,]\d{1,2})"""))
        val urea = extractDouble(rawText, listOf("""(?:Urea|BUN)\s*[:=]?\s*(\d{1,3}(?:[.,]\d)?)"""))
        val ca = extractDouble(rawText, listOf("""(?:Calcium|Ca)\s*[:=]?\s*(\d{1,2}[.,]\d{1,2})"""))
        val phos = extractDouble(rawText, listOf("""(?:Phosphorus|Phosphate|PO4)\s*[:=]?\s*(\d{1,2}[.,]\d{1,2})"""))
        val alb = extractDouble(rawText, listOf("""(?:Albumin)\s*[:=]?\s*(\d[.,]\d{1,2})"""))
        val egfr = extractDouble(rawText, listOf("""(?:eGFR|GFR)\s*[:=]?\s*(\d{1,3}(?:[.,]\d)?)"""))
        val count = listOfNotNull(cr, k, na, hb, urea, ca, phos, alb, egfr).size
        return ParsedLabReadout(
            creatinineMgDl = cr,
            potassiumMeqL = k,
            sodiumMeqL = na,
            hemoglobinGDl = hb,
            ureaMgDl = urea,
            calciumMgDl = ca,
            phosphorusMgDl = phos,
            albuminGDl = alb,
            egfr = egfr,
            detectedCount = count,
        )
    }

    private fun extractInt(text: String, patterns: List<String>): Int? {
        for (p in patterns) {
            val m = Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)).find(text)
            val v = m?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (v != null) return v
        }
        return null
    }

    private fun extractSignedInt(text: String, patterns: List<String>): Int? {
        for (p in patterns) {
            val m = Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)).find(text)
            val v = m?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (v != null) return v
        }
        return null
    }

    private fun extractDouble(text: String, patterns: List<String>): Double? {
        for (p in patterns) {
            val m = Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)).find(text)
            val v = m?.groupValues?.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull()
            if (v != null) return v
        }
        return null
    }

    private fun extractVolumeMl(text: String, patterns: List<String>): Int? {
        for (p in patterns) {
            val m = Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)).find(text) ?: continue
            val num = m.groupValues.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            val unit = m.groupValues.getOrNull(2).orEmpty().lowercase()
            return when {
                unit == "l" || (unit.isEmpty() && num < 10.0) -> (num * 1000.0).toInt()
                else -> num.toInt()
            }
        }
        return null
    }

    private fun extractDurationMinutes(text: String): Int? {
        val m = Regex("""(?:Time\s*(?:Left|Remain|Elapsed)?|Duration)\s*[:=]?\s*(\d{1,2})\s*:\s*(\d{2})""", RegexOption.IGNORE_CASE)
            .find(text) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: return null
        if (h > 12 || min >= 60) return null
        return h * 60 + min
    }

    val sampleFreseniusScreenText = """
        FRESENIUS 4008S
        Qb: 320 mL/min
        Qd: 500 mL/min
        UF Goal: 2.40 L
        UF Removed: 1.65 L
        UF Rate: 600 mL/h
        ART: -145 mmHg
        VEN: 138 mmHg
        TMP: 92 mmHg
        Cond: 13.8 mS/cm
        Temp: 36.5 °C
        Kt/V: 1.38
        Time Left: 01:15
        BP: 134/82
    """.trimIndent()
}
