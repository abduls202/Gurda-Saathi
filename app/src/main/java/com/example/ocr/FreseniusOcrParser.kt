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
    // Digit-like LCD OCR token: allows common segment confusions (O/D->0, I/l/|->1, S/$->5, B->8)
    // and enforces at least one real digit in cleanOcrNumberToken() so normal words are never coerced.
    private const val OCR_INT = """([-−–]?[0-9OoDlI|!S${'$'}B]{1,4})"""
    private const val OCR_DEC = """([-−–]?[0-9OoDlI|!S${'$'}B]{1,4}(?:[.,][0-9OoDlI|!S${'$'}B]{1,3})?)"""
    private const val SEP = """(?:\s*[:=]\s*|[ \t]+|[ \t]*\n[ \t]*)"""

    fun parseDialysisMachineText(rawText: String): ParsedDialysisReadout {
        val text = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace('\u2212', '-')
            .replace('–', '-')
            .replace('—', '-')

        val model = when {
            Regex("5008\\s*S|CorDiax", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius 5008S CorDiax"
            Regex("5008", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius 5008"
            Regex("4008\\s*S", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius 4008S"
            Regex("4008", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius 4008"
            Regex("Fresenius|FMC", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Fresenius Hemodialysis"
            Regex("Nipro|Surdial", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Nipro Surdial"
            Regex("B\\.?\\s*Braun|Dialog", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "B. Braun Dialog+"
            Regex("Gambro|Artis|Baxter|AK\\s*98", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Baxter / Gambro Dialysis"
            else -> "Dialysis Machine (OCR)"
        }

        val qb = extractInt(
            text,
            listOf(
                """(?:Qb|Q[_\s-]?B|Blood\s*Flow|Blood\s*Pump|BFR)$SEP$OCR_INT""",
                """$OCR_INT\s*m[lL]/min""",
            ),
        )?.takeIf { it in 50..600 }

        val qd = extractInt(
            text,
            listOf(
                """(?:Qd|Q[_\s-]?D|Dialysate\s*Flow|D\.?\s*Flow|DFR)$SEP$OCR_INT""",
            ),
        )?.takeIf { it in 200..1200 }

        val ufGoalMl = extractVolumeMl(
            text,
            listOf(
                """(?:UF\s*Goal|Target\s*UF|UF[-\s]*Target|Goal\s*UF|UF\s*Set|Set\s*UF)$SEP$OCR_DEC\s*(L|ml|mL)?""",
            ),
        )

        val ufRemovedMl = extractVolumeMl(
            text,
            listOf(
                """(?:UF\s*Vol(?:ume)?|UF\s*Removed|UF\s*Rem\.?|Cum\.?\s*UF|Actual\s*UF|UF\s*Achieved|UFV|Removed)$SEP$OCR_DEC\s*(L|ml|mL)?""",
            ),
        )

        val ufRate = extractRateMlHr(
            text,
            listOf(
                """(?:UF\s*Rate|UF[-\s]*R|UFR)$SEP$OCR_DEC\s*(L/h|L/hr|m[lL]/h|m[lL]/hr)?""",
                """(?:\bRate\b)$SEP$OCR_INT\s*(?:m[lL]/h|m[lL]/hr)""",
            ),
        )?.takeIf { it in 0..4000 }

        val art = extractInt(
            text,
            listOf(
                """(?:ART(?:erial)?(?:\s*Press(?:ure)?)?|P[_\s-]?art|\bAP\b)$SEP$OCR_INT""",
            ),
        )?.takeIf { it in -450..300 }

        val ven = extractInt(
            text,
            listOf(
                """(?:VEN(?:ous)?(?:\s*Press(?:ure)?)?|P[_\s-]?ven|\bVP\b)$SEP$OCR_INT""",
            ),
        )?.takeIf { it in -50..450 }

        val tmp = extractInt(
            text,
            listOf(
                """(?:T\.?M\.?P\.?|Transmembrane(?:\s*Press(?:ure)?)?)$SEP$OCR_INT""",
            ),
        )?.takeIf { it in -100..500 }

        val cond = extractDouble(
            text,
            listOf(
                """(?:Cond(?:uctivity)?)$SEP$OCR_DEC""",
                """$OCR_DEC\s*mS/cm""",
            ),
        )?.takeIf { it in 10.0..18.0 }

        val temp = extractDouble(
            text,
            listOf(
                """(?:Temp(?:erature)?|Dial\.?\s*Temp)$SEP$OCR_DEC""",
                """$OCR_DEC\s*°?\s*C\b""",
            ),
        )?.takeIf { it in 33.0..40.5 }

        val ktv = extractDouble(
            text,
            listOf(
                """(?:spKt/V|eKt/V|OCM\s*Kt/V|Kt\s*/\s*V|\bOCM\b)$SEP$OCR_DEC""",
            ),
        )?.takeIf { it in 0.2..3.5 }

        val durationMin = extractDurationMinutes(text)

        val bpRegex = Regex(
            """(?:BP|NIBP|Sys\s*/\s*Dia|SBP\s*/\s*DBP)?(?:\s*[:=]\s*|\s+)$OCR_INT\s*/\s*$OCR_INT""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE),
        )
        var sys: Int? = null
        var dia: Int? = null
        for (bpMatch in bpRegex.findAll(text)) {
            val s = cleanOcrNumberToken(bpMatch.groupValues[1])?.toIntOrNull()
            val d = cleanOcrNumberToken(bpMatch.groupValues[2])?.toIntOrNull()
            if (s != null && d != null && s in 60..260 && d in 30..160 && s > d) {
                sys = s
                dia = d
                break
            }
        }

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

    /**
     * Merges a newly analyzed frame with previously accumulated metrics from live OCR so
     * momentarily occluded or flickering labels do not wipe out already captured readouts.
     */
    fun mergeDialysisReadouts(
        accumulated: ParsedDialysisReadout?,
        incoming: ParsedDialysisReadout,
    ): ParsedDialysisReadout {
        if (accumulated == null) return incoming
        val bestModel = when {
            incoming.machineModel != "Dialysis Machine (OCR)" -> incoming.machineModel
            else -> accumulated.machineModel
        }
        val qb = incoming.bloodFlowQb ?: accumulated.bloodFlowQb
        val qd = incoming.dialysateFlowQd ?: accumulated.dialysateFlowQd
        val ufGoal = incoming.ufGoalMl ?: accumulated.ufGoalMl
        val ufRem = incoming.ufRemovedMl ?: accumulated.ufRemovedMl
        val ufRate = incoming.ufRateMlHr ?: accumulated.ufRateMlHr
        val art = incoming.arterialPressure ?: accumulated.arterialPressure
        val ven = incoming.venousPressure ?: accumulated.venousPressure
        val tmp = incoming.tmpPressure ?: accumulated.tmpPressure
        val cond = incoming.conductivityMsCm ?: accumulated.conductivityMsCm
        val temp = incoming.temperatureC ?: accumulated.temperatureC
        val ktv = incoming.ktv ?: accumulated.ktv
        val duration = incoming.durationMinutes ?: accumulated.durationMinutes
        val sys = incoming.systolicBp ?: accumulated.systolicBp
        val dia = incoming.diastolicBp ?: accumulated.diastolicBp
        val count = listOfNotNull(
            qb, qd, ufGoal, ufRem, ufRate, art, ven, tmp, cond, temp, ktv, duration, sys
        ).size
        val bestRaw = if (incoming.rawText.length >= accumulated.rawText.length) {
            incoming.rawText
        } else {
            accumulated.rawText
        }
        return ParsedDialysisReadout(
            machineModel = bestModel,
            bloodFlowQb = qb,
            dialysateFlowQd = qd,
            ufGoalMl = ufGoal,
            ufRemovedMl = ufRem,
            ufRateMlHr = ufRate,
            arterialPressure = art,
            venousPressure = ven,
            tmpPressure = tmp,
            conductivityMsCm = cond,
            temperatureC = temp,
            ktv = ktv,
            durationMinutes = duration,
            systolicBp = sys,
            diastolicBp = dia,
            detectedMetricsCount = count,
            rawText = bestRaw,
        )
    }

    fun parseLabSlipText(rawText: String): ParsedLabReadout {
        val text = rawText.replace("\r\n", "\n").replace("\r", "\n")
        val cr = extractDouble(text, listOf("""(?:Creatinine|S\.?\s*Creatinine|\bCr\b)$SEP$OCR_DEC"""))
        val k = extractDouble(text, listOf("""(?:Potassium|S\.?\s*K\+?|K\+)$SEP$OCR_DEC"""))
        val na = extractDouble(text, listOf("""(?:Sodium|Na\+)$SEP$OCR_DEC"""))
        val hb = extractDouble(text, listOf("""(?:Hemoglobin|Haemoglobin|\bHb\b|\bHGB\b)$SEP$OCR_DEC"""))
        val urea = extractDouble(text, listOf("""(?:Urea|BUN)$SEP$OCR_DEC"""))
        val ca = extractDouble(text, listOf("""(?:Calcium|\bCa\b)$SEP$OCR_DEC"""))
        val phos = extractDouble(text, listOf("""(?:Phosphorus|Phosphate|PO4)$SEP$OCR_DEC"""))
        val alb = extractDouble(text, listOf("""(?:Albumin)$SEP$OCR_DEC"""))
        val egfr = extractDouble(text, listOf("""(?:eGFR|\bGFR\b)$SEP$OCR_DEC"""))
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

    private fun cleanOcrNumberToken(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (!trimmed.any { it.isDigit() }) return null
        return buildString(trimmed.length) {
            for (ch in trimmed) {
                append(
                    when (ch) {
                        'O', 'o', 'D' -> '0'
                        'I', 'l', '|', '!' -> '1'
                        'S', '$' -> '5'
                        'B' -> '8'
                        ',' -> '.'
                        '−', '–', '—' -> '-'
                        else -> ch
                    }
                )
            }
        }
    }

    private fun extractInt(text: String, patterns: List<String>): Int? {
        for (p in patterns) {
            val regex = Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
            for (m in regex.findAll(text)) {
                val cleaned = cleanOcrNumberToken(m.groupValues.getOrNull(1))
                val v = cleaned?.toIntOrNull()
                if (v != null) return v
            }
        }
        return null
    }

    private fun extractDouble(text: String, patterns: List<String>): Double? {
        for (p in patterns) {
            val regex = Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
            for (m in regex.findAll(text)) {
                val cleaned = cleanOcrNumberToken(m.groupValues.getOrNull(1))
                val v = cleaned?.toDoubleOrNull()
                if (v != null) return v
            }
        }
        return null
    }

    private fun extractVolumeMl(text: String, patterns: List<String>): Int? {
        for (p in patterns) {
            val regex = Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
            for (m in regex.findAll(text)) {
                val cleaned = cleanOcrNumberToken(m.groupValues.getOrNull(1)) ?: continue
                val num = cleaned.toDoubleOrNull() ?: continue
                val unit = m.groupValues.getOrNull(2).orEmpty().lowercase()
                return when {
                    unit == "l" || (unit.isEmpty() && num < 10.0) -> (num * 1000.0).toInt()
                    else -> num.toInt()
                }
            }
        }
        return null
    }

    private fun extractRateMlHr(text: String, patterns: List<String>): Int? {
        for (p in patterns) {
            val regex = Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
            for (m in regex.findAll(text)) {
                val cleaned = cleanOcrNumberToken(m.groupValues.getOrNull(1)) ?: continue
                val num = cleaned.toDoubleOrNull() ?: continue
                val unit = m.groupValues.getOrNull(2).orEmpty().lowercase()
                return when {
                    unit.startsWith("l/") -> (num * 1000.0).toInt()
                    else -> num.toInt()
                }
            }
        }
        return null
    }

    private fun extractDurationMinutes(text: String): Int? {
        val m = Regex(
            """(?:UF\s*Time|Time\s*(?:Left|Rem\.?|Remain(?:ing)?|Elapsed)?|Rem\.?\s*Time|Treatment\s*Time|Duration)$SEP$OCR_INT\s*:\s*$OCR_INT""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE),
        ).find(text) ?: return null
        val h = cleanOcrNumberToken(m.groupValues[1])?.toIntOrNull() ?: return null
        val min = cleanOcrNumberToken(m.groupValues[2])?.toIntOrNull() ?: return null
        if (h !in 0..12 || min !in 0..59) return null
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
