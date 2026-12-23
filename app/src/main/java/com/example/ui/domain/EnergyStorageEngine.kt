package com.example.ui.domain

import com.example.ui.model.BatteryCapacityInput
import com.example.ui.model.BatteryCapacityOutput
import com.example.ui.model.BatteryMode
import com.example.ui.model.CalcResult
import com.example.ui.model.CvCapacitanceInput
import com.example.ui.model.CvCapacitanceOutput
import com.example.ui.model.DodInput
import com.example.ui.model.DodMode
import com.example.ui.model.DodOutput
import com.example.ui.model.EfficiencyMode
import com.example.ui.model.EnergyPowerInput
import com.example.ui.model.EnergyPowerMode
import com.example.ui.model.EnergyPowerOutput
import com.example.ui.model.GcdCapacitanceInput
import com.example.ui.model.GcdCapacitanceOutput
import com.example.ui.model.GcdInputMode
import com.example.ui.model.RetentionInput
import com.example.ui.model.RetentionOutput
import com.example.ui.model.SystemEfficiencyInput
import com.example.ui.model.SystemEfficiencyOutput
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

object EnergyStorageEngine {
    const val FARADAY_CONSTANT = 96485.33212 // C / mol

    fun parsePositive(raw: String): Double? {
        val cleaned = raw.trim().replace(",", ".")
        if (cleaned.isEmpty()) return null
        val v = cleaned.toDoubleOrNull() ?: return null
        return if (v.isFinite() && v > 0.0) v else null
    }

    fun parseNonNegative(raw: String): Double? {
        val cleaned = raw.trim().replace(",", ".")
        if (cleaned.isEmpty()) return null
        val v = cleaned.toDoubleOrNull() ?: return null
        return if (v.isFinite() && v >= 0.0) v else null
    }

    fun formatValue(value: Double, decimals: Int = 2): String {
        if (!value.isFinite()) return "—"
        val absVal = abs(value)
        return when {
            absVal == 0.0 -> "0"
            absVal >= 1_000_000 -> String.format(java.util.Locale.US, "%.2e", value)
            absVal >= 100 -> String.format(java.util.Locale.US, "%.1f", value)
            absVal >= 1 -> String.format(java.util.Locale.US, "%.${decimals}f", value)
            absVal >= 0.01 -> String.format(java.util.Locale.US, "%.3f", value)
            else -> String.format(java.util.Locale.US, "%.2e", value)
        }
    }

    fun calculateBatteryCapacity(input: BatteryCapacityInput): CalcResult<BatteryCapacityOutput> {
        return when (input.mode) {
            BatteryMode.DISCHARGE -> {
                if (input.current.isBlank() || input.time.isBlank()) return CalcResult.Empty
                val iA = parsePositive(input.current)?.times(input.currentUnit.toBaseFactor)
                    ?: return CalcResult.Error("Enter a valid positive current.")
                val tS = parsePositive(input.time)?.times(input.timeUnit.toBaseFactor)
                    ?: return CalcResult.Error("Enter a valid positive discharge time.")
                val chargeC = iA * tS
                val capAh = chargeC / 3600.0
                val capMah = capAh * 1000.0
                val vNom = if (input.nominalVoltage.isNotBlank()) {
                    parsePositive(input.nominalVoltage)
                        ?: return CalcResult.Error("Nominal voltage must be positive.")
                } else null
                val energyWh = vNom?.let { capAh * it }
                val primaryVal = if (capAh >= 1.0) capAh else capMah
                val primaryUnit = if (capAh >= 1.0) "Ah" else "mAh"

                CalcResult.Success(
                    BatteryCapacityOutput(
                        primaryValue = primaryVal,
                        primaryUnit = primaryUnit,
                        capacityAh = capAh,
                        capacityMah = capMah,
                        chargeCoulombs = chargeC,
                        energyWh = energyWh,
                    )
                )
            }

            BatteryMode.SPECIFIC -> {
                if (input.current.isBlank() || input.time.isBlank() || input.mass.isBlank()) {
                    return CalcResult.Empty
                }
                val iA = parsePositive(input.current)?.times(input.currentUnit.toBaseFactor)
                    ?: return CalcResult.Error("Enter a valid positive current.")
                val tS = parsePositive(input.time)?.times(input.timeUnit.toBaseFactor)
                    ?: return CalcResult.Error("Enter a valid positive discharge time.")
                val mG = parsePositive(input.mass)?.times(input.massUnit.toBaseFactor)
                    ?: return CalcResult.Error("Enter a valid positive active mass.")

                val chargeC = iA * tS
                val capAh = chargeC / 3600.0
                val capMah = capAh * 1000.0
                val specMahG = capMah / mG
                val specCG = chargeC / mG
                val vNom = if (input.nominalVoltage.isNotBlank()) {
                    parsePositive(input.nominalVoltage)
                        ?: return CalcResult.Error("Nominal voltage must be positive.")
                } else null
                val energyJg = vNom?.let { specMahG * it * 3.6 }

                CalcResult.Success(
                    BatteryCapacityOutput(
                        primaryValue = specMahG,
                        primaryUnit = "mAh/g",
                        capacityAh = capAh,
                        capacityMah = capMah,
                        chargeCoulombs = chargeC,
                        specificMahPerG = specMahG,
                        specificCPerG = specCG,
                        energyWh = vNom?.let { capAh * it },
                        energyJPerG = energyJg,
                    )
                )
            }

            BatteryMode.THEORETICAL -> {
                if (input.electronsN.isBlank() || input.molarMass.isBlank()) return CalcResult.Empty
                val n = parsePositive(input.electronsN)
                    ?: return CalcResult.Error("Electrons transferred (n) must be positive.")
                val m = parsePositive(input.molarMass)
                    ?: return CalcResult.Error("Molar mass (M) must be positive.")
                val theoCG = (n * FARADAY_CONSTANT) / m
                val theoMahG = theoCG / 3.6
                val vNom = if (input.nominalVoltage.isNotBlank()) {
                    parsePositive(input.nominalVoltage)
                        ?: return CalcResult.Error("Nominal voltage must be positive.")
                } else null

                CalcResult.Success(
                    BatteryCapacityOutput(
                        primaryValue = theoMahG,
                        primaryUnit = "mAh/g",
                        specificMahPerG = theoMahG,
                        specificCPerG = theoCG,
                        energyJPerG = vNom?.let { theoMahG * it * 3.6 },
                        note = vNom?.let { "Theoretical energy density: ${formatValue(theoMahG * it)} Wh/kg" },
                    )
                )
            }
        }
    }

    fun calculateCvCapacitance(input: CvCapacitanceInput): CalcResult<CvCapacitanceOutput> {
        if (input.area.isBlank() || input.mass.isBlank() || input.scanRate.isBlank() || input.voltageWindow.isBlank()) {
            return CalcResult.Empty
        }
        val areaAv = parsePositive(input.area)?.times(input.areaUnit.toBaseFactor)
            ?: return CalcResult.Error("Integrated CV area must be a positive number.")
        val massG = parsePositive(input.mass)?.times(input.massUnit.toBaseFactor)
            ?: return CalcResult.Error("Active mass must be positive.")
        val scanVs = parsePositive(input.scanRate)?.times(input.scanRateUnit.toBaseFactor)
            ?: return CalcResult.Error("Scan rate must be positive.")
        val dV = parsePositive(input.voltageWindow)
            ?: return CalcResult.Error("Potential window (ΔV) must be positive.")

        val divisor = if (input.isFullLoop) 2.0 else 1.0
        val rawCs = areaAv / (divisor * massG * scanVs * dV)
        val csFg = rawCs * input.config.multiplier
        val deviceCellCsFg = csFg * input.config.energyBasisFactor
        val qCg = csFg * dV

        return CalcResult.Success(
            CvCapacitanceOutput(
                specificCapacitanceFg = csFg,
                specificCapacitanceMfg = csFg * 1000.0,
                deviceCellCapacitanceFg = deviceCellCsFg,
                specificChargeCg = qCg,
                equivalentMahPerG = qCg / 3.6,
                cellCapacitanceF = rawCs * massG,
                voltageWindowV = dV,
                scanRateVs = scanVs,
                isSwagelok2E = input.config.isSwagelok2E,
            )
        )
    }

    fun calculateGcdCapacitance(input: GcdCapacitanceInput): CalcResult<GcdCapacitanceOutput> {
        val missingRequired = when (input.mode) {
            GcdInputMode.CURRENT_MASS -> input.current.isBlank() || input.mass.isBlank()
            GcdInputMode.CURRENT_DENSITY -> input.currentDensityAg.isBlank()
        } || input.dischargeTime.isBlank() || input.voltageWindow.isBlank()

        if (missingRequired) return CalcResult.Empty

        val tS = parsePositive(input.dischargeTime)?.times(input.timeUnit.toBaseFactor)
            ?: return CalcResult.Error("Discharge time (Δt) must be positive.")
        val dV = parsePositive(input.voltageWindow)
            ?: return CalcResult.Error("Potential window (ΔV) must be positive.")
        val irDrop = if (input.irDrop.isBlank()) {
            0.0
        } else {
            parseNonNegative(input.irDrop)
                ?: return CalcResult.Error("IR drop must be zero or positive.")
        }

        val dVEff = dV - irDrop
        if (dVEff <= 0.0) {
            return CalcResult.Error("IR drop must be smaller than the potential window ΔV.")
        }

        val jAg = when (input.mode) {
            GcdInputMode.CURRENT_MASS -> {
                val iA = parsePositive(input.current)?.times(input.currentUnit.toBaseFactor)
                    ?: return CalcResult.Error("Current must be positive.")
                val mG = parsePositive(input.mass)?.times(input.massUnit.toBaseFactor)
                    ?: return CalcResult.Error("Active mass must be positive.")
                iA / mG
            }

            GcdInputMode.CURRENT_DENSITY -> {
                parsePositive(input.currentDensityAg)
                    ?: return CalcResult.Error("Current density (j) must be positive.")
            }
        }

        val csFg = input.config.multiplier * (jAg * tS) / dVEff
        val deviceCellCsFg = csFg * input.config.energyBasisFactor
        val qCg = csFg * dVEff
        // Energy estimate uses full-cell capacitance (exact for Swagelok 2-E Type 2)
        val estEnergy = (0.5 * deviceCellCsFg * dVEff * dVEff) / 3.6
        val estPower = (estEnergy * 3600.0) / tS

        return CalcResult.Success(
            GcdCapacitanceOutput(
                specificCapacitanceFg = csFg,
                specificCapacitanceMfg = csFg * 1000.0,
                deviceCellCapacitanceFg = deviceCellCsFg,
                effectiveDeltaV = dVEff,
                irDropV = irDrop,
                dischargeTimeS = tS,
                specificChargeCg = qCg,
                equivalentMahPerG = qCg / 3.6,
                estEnergyWhKg = estEnergy,
                estPowerWKg = estPower,
                currentDensityAg = jAg,
                isSwagelok2E = input.config.isSwagelok2E,
            )
        )
    }

    fun calculateEnergyPower(input: EnergyPowerInput): CalcResult<EnergyPowerOutput> {
        val density = if (input.densityGcm3.isNotBlank()) {
            parsePositive(input.densityGcm3)
                ?: return CalcResult.Error("Material density must be positive.")
        } else null

        return when (input.mode) {
            EnergyPowerMode.SUPERCAPACITOR -> {
                if (input.specificCap.isBlank() || input.voltageWindow.isBlank() || input.dischargeTime.isBlank()) {
                    return CalcResult.Empty
                }
                val enteredCsFg = parsePositive(input.specificCap)?.times(input.capUnit.toBaseFactor)
                    ?: return CalcResult.Error("Specific capacitance must be positive.")
                val dV = parsePositive(input.voltageWindow)
                    ?: return CalcResult.Error("Operating voltage (ΔV) must be positive.")
                val tS = parsePositive(input.dischargeTime)?.times(input.timeUnit.toBaseFactor)
                    ?: return CalcResult.Error("Discharge time must be positive.")

                val basisFactor = if (input.cellSystem == com.example.ui.model.CellSystem.SWAGELOK_2E) {
                    input.capBasis.factor
                } else {
                    1.0
                }
                val effectiveCellCsFg = enteredCsFg * basisFactor
                val eWhKg = (0.5 * effectiveCellCsFg * dV * dV) / 3.6
                val eJg = eWhKg * 3.6
                val pWKg = (eWhKg * 3600.0) / tS

                val maxPowerEsr = if (input.esrOhm.isNotBlank() && input.mass.isNotBlank()) {
                    val esr = parsePositive(input.esrOhm)
                        ?: return CalcResult.Error("ESR must be positive.")
                    val massKg = parsePositive(input.mass)?.times(input.massUnit.toBaseFactor)?.div(1000.0)
                        ?: return CalcResult.Error("Mass must be positive.")
                    (dV * dV) / (4.0 * esr * massKg)
                } else null

                CalcResult.Success(
                    EnergyPowerOutput(
                        energyWhKg = eWhKg,
                        powerWKg = pWKg,
                        energyJg = eJg,
                        powerKwKg = pWKg / 1000.0,
                        effectiveCellCsFg = effectiveCellCsFg,
                        energyVolWhL = density?.let { eWhKg * it },
                        powerVolWL = density?.let { pWKg * it },
                        maxPowerEsrWKg = maxPowerEsr,
                        classificationLabel = classifyRagone(eWhKg, pWKg),
                    )
                )
            }

            EnergyPowerMode.BATTERY -> {
                if (input.specificCapacityMahG.isBlank() || input.avgVoltage.isBlank() || input.dischargeTime.isBlank()) {
                    return CalcResult.Empty
                }
                val capMahG = parsePositive(input.specificCapacityMahG)
                    ?: return CalcResult.Error("Specific capacity must be positive.")
                val vAvg = parsePositive(input.avgVoltage)
                    ?: return CalcResult.Error("Average voltage must be positive.")
                val tS = parsePositive(input.dischargeTime)?.times(input.timeUnit.toBaseFactor)
                    ?: return CalcResult.Error("Discharge time must be positive.")
                val tH = tS / 3600.0

                val eWhKg = capMahG * vAvg // 1 mAh/g * V = 1 Wh/kg
                val pWKg = eWhKg / tH

                CalcResult.Success(
                    EnergyPowerOutput(
                        energyWhKg = eWhKg,
                        powerWKg = pWKg,
                        energyJg = eWhKg * 3.6,
                        powerKwKg = pWKg / 1000.0,
                        energyVolWhL = density?.let { eWhKg * it },
                        powerVolWL = density?.let { pWKg * it },
                        classificationLabel = classifyRagone(eWhKg, pWKg),
                    )
                )
            }
        }
    }

    private fun classifyRagone(energyWhKg: Double, powerWKg: Double): String {
        val logE = log10(energyWhKg.coerceAtLeast(1e-3))
        val logP = log10(powerWKg.coerceAtLeast(1e-3))
        return when {
            logP >= 4.0 && logE < 0.7 -> "Capacitor Regime"
            logE in 0.5..1.8 && logP >= 2.3 -> "Supercapacitor Regime"
            logE > 1.6 && logP < 3.5 -> "Battery Regime"
            logE > 2.3 && logP < 2.2 -> "High-Energy / Fuel Cell Regime"
            else -> "Hybrid Storage Regime"
        }
    }

    fun calculateEfficiency(input: SystemEfficiencyInput): CalcResult<SystemEfficiencyOutput> {
        return when (input.mode) {
            EfficiencyMode.CELL -> {
                if (input.chargeCap.isBlank() || input.dischargeCap.isBlank() ||
                    input.avgChargeV.isBlank() || input.avgDischargeV.isBlank()
                ) {
                    return CalcResult.Empty
                }
                val qC = parsePositive(input.chargeCap)?.times(input.capUnit.toBaseFactor)
                    ?: return CalcResult.Error("Charge capacity must be positive.")
                val qD = parsePositive(input.dischargeCap)?.times(input.capUnit.toBaseFactor)
                    ?: return CalcResult.Error("Discharge capacity must be positive.")
                val vC = parsePositive(input.avgChargeV)
                    ?: return CalcResult.Error("Average charge voltage must be positive.")
                val vD = parsePositive(input.avgDischargeV)
                    ?: return CalcResult.Error("Average discharge voltage must be positive.")

                val ce = (qD / qC) * 100.0
                val ve = (vD / vC) * 100.0
                val ee = (ce * ve) / 100.0
                val loss = (100.0 - ee).coerceAtLeast(0.0)

                CalcResult.Success(
                    SystemEfficiencyOutput(
                        primaryEfficiencyPct = ee,
                        coulombicPct = ce,
                        voltaicPct = ve,
                        energyEffPct = ee,
                        totalLossPct = loss,
                    )
                )
            }

            EfficiencyMode.ROUND_TRIP -> {
                if (input.energyIn.isBlank() || input.energyOut.isBlank()) return CalcResult.Empty
                val eIn = parsePositive(input.energyIn)
                    ?: return CalcResult.Error("Input energy must be positive.")
                val eOut = parsePositive(input.energyOut)
                    ?: return CalcResult.Error("Output energy must be positive.")
                val pcs = if (input.pcsEfficiencyPct.isBlank()) 100.0 else {
                    parsePositive(input.pcsEfficiencyPct)
                        ?: return CalcResult.Error("PCS efficiency must be between 0 and 100%.")
                }
                if (pcs > 100.0) return CalcResult.Error("PCS efficiency cannot exceed 100%.")
                val aux = if (input.auxLossPct.isBlank()) 0.0 else {
                    parseNonNegative(input.auxLossPct)
                        ?: return CalcResult.Error("Auxiliary loss must be 0% or higher.")
                }
                if (aux >= 100.0) return CalcResult.Error("Auxiliary loss must be under 100%.")

                val storageEff = (eOut / eIn) * 100.0
                val systemEff = storageEff * (pcs / 100.0) * ((100.0 - aux) / 100.0)
                val delivered = eIn * (systemEff / 100.0)
                val lost = (eIn - delivered).coerceAtLeast(0.0)

                CalcResult.Success(
                    SystemEfficiencyOutput(
                        primaryEfficiencyPct = systemEff,
                        energyEffPct = systemEff,
                        storageOnlyPct = storageEff,
                        pcsEffPct = pcs,
                        auxLossPct = aux,
                        totalLossPct = (100.0 - systemEff).coerceAtLeast(0.0),
                        energyLostAmount = lost,
                        energyUnitLabel = input.energyUnit.label,
                    )
                )
            }
        }
    }

    fun calculateRetention(input: RetentionInput): CalcResult<RetentionOutput> {
        if (input.initialCap.isBlank() || input.finalCap.isBlank()) return CalcResult.Empty
        val c0 = parsePositive(input.initialCap)
            ?: return CalcResult.Error("Initial value (C₀) must be positive.")
        val cn = parseNonNegative(input.finalCap)
            ?: return CalcResult.Error("Final value (Cₙ) must be zero or positive.")
        val eolTarget = if (input.eolTargetPct.isBlank()) 80.0 else {
            parsePositive(input.eolTargetPct)
                ?: return CalcResult.Error("EoL target must be between 1% and 99%.")
        }
        if (eolTarget >= 100.0) return CalcResult.Error("EoL target must be under 100%.")

        val retentionPct = (cn / c0) * 100.0
        val fadePct = 100.0 - retentionPct
        val isGain = retentionPct > 100.0

        val cycles = if (input.cycleCount.isNotBlank()) {
            parsePositive(input.cycleCount)
                ?: return CalcResult.Error("Cycle count must be positive.")
        } else null

        val fadePerCycle = if (cycles != null && !isGain) fadePct / cycles else null
        val fadePer1000 = fadePerCycle?.times(1000.0)
        val eolCycle = if (cycles != null && fadePct > 0.001) {
            cycles * (100.0 - eolTarget) / fadePct
        } else null
        val remaining = if (eolCycle != null && cycles != null) {
            (eolCycle - cycles).coerceAtLeast(0.0)
        } else null

        return CalcResult.Success(
            RetentionOutput(
                retentionPct = retentionPct,
                fadePct = fadePct,
                isActivationGain = isGain,
                fadePerCyclePct = fadePerCycle,
                fadePer1000Pct = fadePer1000,
                estimatedEolCycle = eolCycle,
                remainingCyclesToEol = remaining,
                cycleCount = cycles,
                eolTargetPct = eolTarget,
            )
        )
    }

    fun calculateDod(input: DodInput): CalcResult<DodOutput> {
        val vNom = if (input.nominalVoltage.isNotBlank()) {
            parsePositive(input.nominalVoltage)
                ?: return CalcResult.Error("Nominal voltage must be positive.")
        } else null
        val pLoadW = if (input.loadPower.isNotBlank()) {
            parsePositive(input.loadPower)?.times(input.powerUnit.toBaseFactor)
                ?: return CalcResult.Error("Load power must be positive.")
        } else null

        return when (input.mode) {
            DodMode.BY_CAPACITY -> {
                if (input.nominalCap.isBlank() || input.dischargedCap.isBlank()) return CalcResult.Empty
                val cNomAh = parsePositive(input.nominalCap)?.times(input.capUnit.toBaseFactor)
                    ?: return CalcResult.Error("Nominal capacity must be positive.")
                val cDisAh = parseNonNegative(input.dischargedCap)?.times(input.capUnit.toBaseFactor)
                    ?: return CalcResult.Error("Discharged capacity must be zero or positive.")
                if (cDisAh > cNomAh) {
                    return CalcResult.Error("Discharged capacity cannot exceed nominal capacity.")
                }

                val dod = (cDisAh / cNomAh) * 100.0
                val remSoc = 100.0 - dod
                val remAh = cNomAh - cDisAh
                val nomWh = vNom?.let { cNomAh * it }
                val usableWh = vNom?.let { cDisAh * it }
                val runtimeH = if (usableWh != null && pLoadW != null) usableWh / pLoadW else null

                CalcResult.Success(
                    DodOutput(
                        dodPct = dod,
                        remainingSocPct = remSoc,
                        socMaxPct = 100.0,
                        socMinPct = remSoc,
                        usableOrDischargedCapAh = cDisAh,
                        remainingCapAh = remAh,
                        nominalCapAh = cNomAh,
                        usableEnergyWh = usableWh,
                        nominalEnergyWh = nomWh,
                        runtimeHours = runtimeH,
                    )
                )
            }

            DodMode.BY_SOC_WINDOW -> {
                if (input.nominalCap.isBlank() || input.socMaxPct.isBlank() || input.socMinPct.isBlank()) {
                    return CalcResult.Empty
                }
                val cNomAh = parsePositive(input.nominalCap)?.times(input.capUnit.toBaseFactor)
                    ?: return CalcResult.Error("Nominal capacity must be positive.")
                val socMax = parseNonNegative(input.socMaxPct)
                    ?: return CalcResult.Error("Upper SoC must be between 0% and 100%.")
                val socMin = parseNonNegative(input.socMinPct)
                    ?: return CalcResult.Error("Lower SoC must be between 0% and 100%.")
                if (socMax > 100.0 || socMin > 100.0) {
                    return CalcResult.Error("SoC limits cannot exceed 100%.")
                }
                if (socMax <= socMin) {
                    return CalcResult.Error("Upper SoC must be greater than lower SoC.")
                }

                val dod = socMax - socMin
                val usableAh = cNomAh * (dod / 100.0)
                val reserveAh = cNomAh - usableAh
                val nomWh = vNom?.let { cNomAh * it }
                val usableWh = vNom?.let { usableAh * it }
                val runtimeH = if (usableWh != null && pLoadW != null) usableWh / pLoadW else null

                CalcResult.Success(
                    DodOutput(
                        dodPct = dod,
                        remainingSocPct = socMin,
                        socMaxPct = socMax,
                        socMinPct = socMin,
                        usableOrDischargedCapAh = usableAh,
                        remainingCapAh = reserveAh,
                        nominalCapAh = cNomAh,
                        usableEnergyWh = usableWh,
                        nominalEnergyWh = nomWh,
                        runtimeHours = runtimeH,
                    )
                )
            }
        }
    }

    /** Normalized helper for plotting power ratio in log-log Ragone chart */
    fun clampedRatio(value: Double, min: Double, max: Double): Float {
        return ((value - min) / (max - min)).toFloat().coerceIn(0f, 1f)
    }

    /** Format hours into "Xh Ym" friendly readout */
    fun formatRuntime(hours: Double): String {
        if (!hours.isFinite() || hours < 0) return "—"
        val totalMinutes = (hours * 60.0).toInt()
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h >= 48 -> String.format(java.util.Locale.US, "%.1f days", hours / 24.0)
            h > 0 -> "${h}h ${m}m"
            m > 0 -> "${m} min"
            else -> "${(hours * 3600).toInt()} s"
        }
    }

    /** Helper for exact exponential curve sampling for retention plots */
    fun sampleLinearDecay(c0Pct: Double = 100.0, slopePerCycle: Double, maxCycles: Double, steps: Int = 24): List<Pair<Double, Double>> {
        if (steps <= 1) return listOf(0.0 to c0Pct)
        return (0..steps).map { i ->
            val x = (maxCycles * i) / steps
            val y = (c0Pct - slopePerCycle * x).coerceIn(0.0, 130.0)
            x to y
        }
    }

    /** Check if a ratio has valid precision */
    fun safePercent(num: Double, den: Double): Double {
        if (den == 0.0 || !num.isFinite() || !den.isFinite()) return 0.0
        return (num / den * 100.0).coerceAtLeast(0.0)
    }

    /** Computes ideal triangle peak ratio for GCD plotting */
    fun gcdIrDropFraction(irDrop: Double, dV: Double): Float {
        if (dV <= 0.0 || irDrop <= 0.0) return 0f
        return (irDrop / dV).toFloat().coerceIn(0f, 0.55f)
    }

    /** Computes log-scale position between decade bounds */
    fun logPosition(value: Double, minExp: Double, maxExp: Double): Float {
        if (value <= 0.0 || !value.isFinite()) return 0f
        val exp = log10(value)
        return ((exp - minExp) / (maxExp - minExp)).toFloat().coerceIn(0f, 1f)
    }

    /** Exponential interpolation utility */
    fun tenPow(exp: Double): Double = 10.0.pow(exp)
}
