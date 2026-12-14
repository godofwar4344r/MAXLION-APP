package com.shreemadhav.maxxlion.core.network

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Generates realistic Elejoy PAB500W3V2M telemetry payloads matching exact hardware scaling
 * for offline UI/field verification before connecting to the physical ESP32 SoftAP.
 */
object InverterSimulator {

    private var tick = 0
    private var simulatedLowSoc = 20

    fun nextParamsJson(injectFault: Boolean): String {
        tick++
        val wave = ((tick % 10) - 5) * 4
        val vAc = 2304 + (tick % 3) * 2          // 230.4 V
        val power = 320 + wave                   // ~320 W
        val iAc = ((power / 230.4) * 100).roundToInt() // ~1.39 A -> 139
        val fOut = 5000 + (tick % 2)             // 50.00 Hz
        val powerDisplay = (power / 500.0 * 500.0).roundToInt().coerceIn(0, 500) // Load% = /5
        val vBat = 1328 + (tick % 4)             // 13.28 V
        val ppvo = 415 + wave                    // 415 W solar
        val vpvi = 384 + (tick % 3)              // 38.4 V solar
        val iBat = if (ppvo > power) 680 else -420 // +6.80 A charging or -4.20 A discharging
        val socBat = (840 + (tick % 6)).coerceAtLeast(simulatedLowSoc * 10) // 84.0%
        val vacGrid = 2285                       // 228.5 V grid
        val tempBat = 31
        val tempIgbt = 42 + (tick % 3)
        // Bit 0 (Inverter)=1, Bit 3 (PV Chg)=8, Bit 13 (AUTO)=8192 -> 8201
        val dcState = (1 shl 0) or (1 shl 3) or (1 shl 13)
        val err = if (injectFault) 12 else 0
        val err2dc = if (injectFault) 4 else 0
        val err3pv = 0

        return """
            {
              "V_ac": $vAc,
              "I_ac": $iAc,
              "Fout": $fOut,
              "Power": $power,
              "Power_display": $powerDisplay,
              "V_bat": $vBat,
              "I_bat": $iBat,
              "Soc_bat": $socBat,
              "Vpvi": $vpvi,
              "Ppvo": $ppvo,
              "Vac": $vacGrid,
              "TempBattery": $tempBat,
              "Tigbt": $tempIgbt,
              "DCState": $dcState,
              "Error": $err,
              "Err2dc": $err2dc,
              "Err3pv": $err3pv,
              "SimLowSoc": $simulatedLowSoc
            }
        """.trimIndent()
    }

    fun readSimulatedVersion(): String {
        // Exactly 40 chars: [0..10] Front, [10..20] Rear, [20..40] Checksums
        val front = "MXL-F2.40 "
        val rear = "PAB500-R12"
        val csum = "A7F912C409B8E11D3A02"
        return front + rear + csum
    }

    fun setSimulatedLowSoc(soc: Int) {
        simulatedLowSoc = soc.coerceIn(0, 100)
    }

    fun restoreSimulatedDefaults() {
        simulatedLowSoc = 20
    }
}
