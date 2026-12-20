package com.shreemadhav.maxxlion.core.network

import kotlin.math.roundToInt

/**
 * Generates realistic Elejoy PAB500W3V2M_Iset telemetry payloads matching exact hardware scaling
 * for offline UI/field verification before connecting to the physical ESP32 SoftAP.
 */
object InverterSimulator {

    private var tick = 0
    private var simulatedLowSoc = 20

    fun nextParamsJson(injectFault: Boolean): String {
        tick++
        val wave = ((tick % 10) - 5) * 4
        val vAc = 2304 + (tick % 3) * 2
        val power = 320 + wave
        val iAc = ((power / 230.4) * 100).roundToInt()
        val vDc = 4071 + (tick % 4)
        val fOut = 5000 + (tick % 2)
        val powerDisplay = (power / 500.0 * 500.0).roundToInt().coerceIn(0, 500)
        val vBat = 1328 + (tick % 4)
        val ppvo = 415 + wave
        val vpvi = 384 + (tick % 3)
        val iBat = if (ppvo > power) 680 else -420
        val socBat = (840 + (tick % 6)).coerceAtLeast(simulatedLowSoc * 10)
        val vacGrid = 2285
        val tempPcb = 41
        val tempIgbt = 46 + (tick % 3)
        // Bit 0 (Inverter)=1, Bit 3 (PV Chg)=8, Bit 13 (AUTO)=8192 -> 8201
        val dcState = (1 shl 0) or (1 shl 3) or (1 shl 13)
        val err = if (injectFault) 12 else 0
        val err2dc = if (injectFault) 4 else 0
        val err3pv = 0

        return """
            {
              "ESP_version": "PAB500W3V2M_0x978F",
              "ESP_name": "PAB500W3V2M_DEMO01",
              "inverter_valid": true,
              "dc_valid": true,
              "pv_valid": true,
              "V_ac": $vAc,
              "I_ac": $iAc,
              "V_dc": $vDc,
              "Fout": $fOut,
              "Power": $power,
              "Power_display": $powerDisplay,
              "V_bat": $vBat,
              "I_bat": $iBat,
              "Soc_bat": $socBat,
              "Vpvi": $vpvi,
              "Ppvo": $ppvo,
              "Vac": $vacGrid,
              "Iac": 0,
              "PllAmplitude": 5000,
              "T_pcb_1": $tempPcb,
              "Tigbt": $tempIgbt,
              "RuntimeSeconds": ${1240 + tick * 2},
              "DCState": $dcState,
              "Error": $err,
              "Err2dc": $err2dc,
              "Err3pv": $err3pv,
              "SimLowSoc": $simulatedLowSoc
            }
        """.trimIndent()
    }

    fun readSimulatedVersion(): String {
        // 40 chars: [0..10) Front, [10..20) Rear, [20..30) FrontCsum, [30..40) RearCsum
        val front = "1.4.261123"
        val rear = "1.4.261123"
        val frontCsum = "A7F912C409"
        val rearCsum = "B8E11D3A02"
        return front + rear + frontCsum + rearCsum
    }

    fun setSimulatedLowSoc(soc: Int) {
        simulatedLowSoc = soc.coerceIn(0, 100)
    }

    fun restoreSimulatedDefaults() {
        simulatedLowSoc = 20
    }
}
