package com.example

import com.example.ui.domain.EnergyStorageEngine
import com.example.ui.model.BatteryCapacityInput
import com.example.ui.model.BatteryMode
import com.example.ui.model.CalcResult
import com.example.ui.model.CapacitanceUnit
import com.example.ui.model.CapacityUnit
import com.example.ui.model.CurrentUnit
import com.example.ui.model.CvAreaUnit
import com.example.ui.model.CvCapacitanceInput
import com.example.ui.model.DodInput
import com.example.ui.model.DodMode
import com.example.ui.model.EfficiencyMode
import com.example.ui.model.ElectrodeConfig
import com.example.ui.model.EnergyPowerInput
import com.example.ui.model.EnergyPowerMode
import com.example.ui.model.EnergyUnit
import com.example.ui.model.GcdCapacitanceInput
import com.example.ui.model.GcdInputMode
import com.example.ui.model.MassUnit
import com.example.ui.model.PowerUnit
import com.example.ui.model.RetentionInput
import com.example.ui.model.ScanRateUnit
import com.example.ui.model.SystemEfficiencyInput
import com.example.ui.model.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnergyStorageEngineTest {

    @Test
    fun batteryCapacity_dischargeAndTheoretical_accurate() {
        val discharge = EnergyStorageEngine.calculateBatteryCapacity(
            BatteryCapacityInput(
                mode = BatteryMode.DISCHARGE,
                current = "500",
                currentUnit = CurrentUnit.MA,
                time = "6.4",
                timeUnit = TimeUnit.HOUR,
                nominalVoltage = "3.7",
            )
        )
        assertTrue(discharge is CalcResult.Success)
        val dOut = (discharge as CalcResult.Success).data
        assertEquals(3.2, dOut.capacityAh!!, 1e-4)
        assertEquals(3200.0, dOut.capacityMah!!, 1e-2)
        assertEquals(11.84, dOut.energyWh!!, 1e-3)

        // LiCoO2 theoretical: n=1, M=97.87 g/mol -> ~273.85 mAh/g
        val theo = EnergyStorageEngine.calculateBatteryCapacity(
            BatteryCapacityInput(
                mode = BatteryMode.THEORETICAL,
                electronsN = "1",
                molarMass = "97.87",
            )
        )
        assertTrue(theo is CalcResult.Success)
        val tOut = (theo as CalcResult.Success).data
        assertEquals(273.85, tOut.specificMahPerG!!, 0.05)
    }

    @Test
    fun cvCapacitance_fullLoopAndTwoElectrode_accurate() {
        // 0.02 A*V / (2 * 0.002 g * 0.01 V/s * 1.0 V) = 500 F/g
        val res = EnergyStorageEngine.calculateCvCapacitance(
            CvCapacitanceInput(
                area = "20",
                areaUnit = CvAreaUnit.MA_V,
                isFullLoop = true,
                mass = "2",
                massUnit = MassUnit.MG,
                scanRate = "10",
                scanRateUnit = ScanRateUnit.MV_S,
                voltageWindow = "1.0",
                config = ElectrodeConfig.THREE_ELECTRODE,
            )
        )
        assertTrue(res is CalcResult.Success)
        assertEquals(500.0, (res as CalcResult.Success).data.specificCapacitanceFg, 1e-4)

        // Symmetric 2-electrode Swagelok Type 2 (Total mass, x4)
        val sym = EnergyStorageEngine.calculateCvCapacitance(
            CvCapacitanceInput(
                area = "20",
                areaUnit = CvAreaUnit.MA_V,
                isFullLoop = true,
                mass = "2",
                massUnit = MassUnit.MG,
                scanRate = "10",
                scanRateUnit = ScanRateUnit.MV_S,
                voltageWindow = "1.0",
                config = ElectrodeConfig.SWAGELOK_2E_TOTAL_MASS,
            )
        )
        val symOut = (sym as CalcResult.Success).data
        assertEquals(2000.0, symOut.specificCapacitanceFg, 1e-4)
        assertEquals(500.0, symOut.deviceCellCapacitanceFg, 1e-4)

        // Symmetric 2-electrode Swagelok Type 2 (1-Electrode mass, x2)
        val symOne = EnergyStorageEngine.calculateCvCapacitance(
            CvCapacitanceInput(
                area = "20",
                areaUnit = CvAreaUnit.MA_V,
                isFullLoop = true,
                mass = "1",
                massUnit = MassUnit.MG,
                scanRate = "10",
                scanRateUnit = ScanRateUnit.MV_S,
                voltageWindow = "1.0",
                config = ElectrodeConfig.SWAGELOK_2E_ONE_MASS,
            )
        )
        val symOneOut = (symOne as CalcResult.Success).data
        assertEquals(2000.0, symOneOut.specificCapacitanceFg, 1e-4)
        assertEquals(500.0, symOneOut.deviceCellCapacitanceFg, 1e-4)

        // Full-cell Swagelok Type 2 (x1)
        val symCell = EnergyStorageEngine.calculateCvCapacitance(
            CvCapacitanceInput(
                area = "20",
                areaUnit = CvAreaUnit.MA_V,
                isFullLoop = true,
                mass = "2",
                massUnit = MassUnit.MG,
                scanRate = "10",
                scanRateUnit = ScanRateUnit.MV_S,
                voltageWindow = "1.0",
                config = ElectrodeConfig.SWAGELOK_2E_CELL,
            )
        )
        val symCellOut = (symCell as CalcResult.Success).data
        assertEquals(500.0, symCellOut.specificCapacitanceFg, 1e-4)
        assertEquals(500.0, symCellOut.deviceCellCapacitanceFg, 1e-4)
    }

    @Test
    fun swagelok2E_energyDensityBasis_accurate() {
        // 200 F/g single-electrode in symmetric 2-E Swagelok Type 2 -> C_cell = 50 F/g
        // E = 0.5 * 50 * 2^2 / 3.6 = 27.7778 Wh/kg
        val res = EnergyStorageEngine.calculateEnergyPower(
            EnergyPowerInput(
                mode = EnergyPowerMode.SUPERCAPACITOR,
                cellSystem = com.example.ui.model.CellSystem.SWAGELOK_2E,
                capBasis = com.example.ui.model.EnergyCapBasis.SYMMETRIC_ELECTRODE,
                specificCap = "200",
                capUnit = CapacitanceUnit.F_G,
                voltageWindow = "2.0",
                dischargeTime = "100",
                timeUnit = TimeUnit.SEC,
            )
        )
        assertTrue(res is CalcResult.Success)
        val out = (res as CalcResult.Success).data
        assertEquals(50.0, out.effectiveCellCsFg!!, 1e-4)
        assertEquals(27.778, out.energyWhKg, 0.01)
    }

    @Test
    fun gcdCapacitance_irDropAndValidation_accurate() {
        // j = 1 A/g, t = 200 s, dV = 1.0 V, IR = 0.0 V -> 200 F/g
        val res = EnergyStorageEngine.calculateGcdCapacitance(
            GcdCapacitanceInput(
                mode = GcdInputMode.CURRENT_DENSITY,
                currentDensityAg = "1.0",
                dischargeTime = "200",
                timeUnit = TimeUnit.SEC,
                voltageWindow = "1.0",
                irDrop = "0",
            )
        )
        assertTrue(res is CalcResult.Success)
        assertEquals(200.0, (res as CalcResult.Success).data.specificCapacitanceFg, 1e-4)

        // IR drop >= dV must produce error
        val err = EnergyStorageEngine.calculateGcdCapacitance(
            GcdCapacitanceInput(
                mode = GcdInputMode.CURRENT_DENSITY,
                currentDensityAg = "1.0",
                dischargeTime = "200",
                voltageWindow = "0.8",
                irDrop = "0.9",
            )
        )
        assertTrue(err is CalcResult.Error)
    }

    @Test
    fun energyPowerDensity_supercapAndBattery_accurate() {
        // Supercap: Cs=200 F/g, dV=2.0 V, t=100 s -> E = 0.5*200*4/3.6 = 111.111 Wh/kg, P = 4000 W/kg
        val sc = EnergyStorageEngine.calculateEnergyPower(
            EnergyPowerInput(
                mode = EnergyPowerMode.SUPERCAPACITOR,
                specificCap = "200",
                capUnit = CapacitanceUnit.F_G,
                voltageWindow = "2.0",
                dischargeTime = "100",
                timeUnit = TimeUnit.SEC,
                densityGcm3 = "1.2",
            )
        )
        assertTrue(sc is CalcResult.Success)
        val scOut = (sc as CalcResult.Success).data
        assertEquals(111.111, scOut.energyWhKg, 0.01)
        assertEquals(4000.0, scOut.powerWKg, 0.1)
        assertEquals(133.333, scOut.energyVolWhL!!, 0.05)

        // Battery: 170 mAh/g * 3.7 V = 629 Wh/kg over 1 h -> 629 W/kg
        val bat = EnergyStorageEngine.calculateEnergyPower(
            EnergyPowerInput(
                mode = EnergyPowerMode.BATTERY,
                specificCapacityMahG = "170",
                avgVoltage = "3.7",
                dischargeTime = "1",
                timeUnit = TimeUnit.HOUR,
            )
        )
        assertTrue(bat is CalcResult.Success)
        assertEquals(629.0, (bat as CalcResult.Success).data.energyWhKg, 1e-3)
        assertEquals(629.0, (bat as CalcResult.Success).data.powerWKg, 1e-3)
    }

    @Test
    fun efficiency_cellAndRoundTrip_accurate() {
        val cell = EnergyStorageEngine.calculateEfficiency(
            SystemEfficiencyInput(
                mode = EfficiencyMode.CELL,
                chargeCap = "1000",
                dischargeCap = "990",
                avgChargeV = "4.0",
                avgDischargeV = "3.8",
            )
        )
        assertTrue(cell is CalcResult.Success)
        val out = (cell as CalcResult.Success).data
        assertEquals(99.0, out.coulombicPct!!, 1e-3)
        assertEquals(95.0, out.voltaicPct!!, 1e-3)
        assertEquals(94.05, out.energyEffPct, 1e-3)

        val ess = EnergyStorageEngine.calculateEfficiency(
            SystemEfficiencyInput(
                mode = EfficiencyMode.ROUND_TRIP,
                energyIn = "100",
                energyOut = "90",
                energyUnit = EnergyUnit.KWH,
                pcsEfficiencyPct = "95",
                auxLossPct = "2",
            )
        )
        assertTrue(ess is CalcResult.Success)
        assertEquals(83.79, (ess as CalcResult.Success).data.primaryEfficiencyPct, 0.01)
    }

    @Test
    fun retentionAndDod_accurate() {
        val ret = EnergyStorageEngine.calculateRetention(
            RetentionInput(
                initialCap = "300",
                finalCap = "270",
                cycleCount = "5000",
                eolTargetPct = "80",
            )
        )
        assertTrue(ret is CalcResult.Success)
        val rOut = (ret as CalcResult.Success).data
        assertEquals(90.0, rOut.retentionPct, 1e-3)
        assertEquals(10.0, rOut.fadePct, 1e-3)
        assertEquals(10000.0, rOut.estimatedEolCycle!!, 1.0)
        assertEquals(5000.0, rOut.remainingCyclesToEol!!, 1.0)

        val dod = EnergyStorageEngine.calculateDod(
            DodInput(
                mode = DodMode.BY_SOC_WINDOW,
                nominalCap = "100",
                capUnit = CapacityUnit.AH,
                nominalVoltage = "48",
                socMaxPct = "90",
                socMinPct = "20",
                loadPower = "1.68",
                powerUnit = PowerUnit.KW,
            )
        )
        assertTrue(dod is CalcResult.Success)
        val dOut = (dod as CalcResult.Success).data
        assertEquals(70.0, dOut.dodPct, 1e-3)
        assertEquals(3360.0, dOut.usableEnergyWh!!, 1e-2)
        assertNotNull(dOut.runtimeHours)
        assertEquals(2.0, dOut.runtimeHours!!, 1e-3)
    }
}
