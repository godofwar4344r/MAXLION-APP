package com.shreemadhav.maxxlion.core.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

data class RawFieldVerification(
    val key: String,
    val description: String,
    val rawValue: String,
    val formula: String,
    val scaledValue: String,
    val isMissing: Boolean = false
)

data class DcStateFlags(
    val rawValue: Int,
    val isInverter: Boolean,
    val isBypass: Boolean,
    val isGridCharging: Boolean,
    val isPvCharging: Boolean,
    val isAutoMode: Boolean,
    val isUpsMode: Boolean
) {
    val activeLabels: List<String>
        get() = buildList {
            if (isInverter) add("Inverter")
            if (isBypass) add("Bypass")
            if (isGridCharging) add("Grid Chg")
            if (isPvCharging) add("PV Chg")
            if (isAutoMode) add("AUTO")
            if (isUpsMode) add("UPS")
        }

    val hexString: String
        get() = "0x%04X".format(rawValue and 0xFFFF)

    val binaryString: String
        get() = Integer.toBinaryString(rawValue and 0xFFFF).padStart(16, '0')
            .chunked(4).joinToString(" ")

    val activeBitIndices: List<Int>
        get() = (0..15).filter { (rawValue and (1 shl it)) != 0 }

    companion object {
        fun fromU16(raw: Int): DcStateFlags {
            val u16 = raw and 0xFFFF
            return DcStateFlags(
                rawValue = u16,
                isInverter = (u16 and (1 shl 0)) != 0,
                isBypass = (u16 and (1 shl 1)) != 0,
                isGridCharging = (u16 and (1 shl 2)) != 0,
                isPvCharging = (u16 and (1 shl 3)) != 0,
                isAutoMode = (u16 and (1 shl 13)) != 0,
                isUpsMode = (u16 and (1 shl 14)) != 0
            )
        }
    }
}

data class InverterFault(
    val registerName: String,
    val code: Int,
    val title: String,
    val detail: String
)

data class InverterVersionInfo(
    val rawText: String,
    val frontVersion: String,
    val rearVersion: String,
    val frontChecksum: String,
    val rearChecksum: String,
    val byteLength: Int
) {
    /** Compatibility helper combining checksum slices when present. */
    val checksums: String
        get() = listOf(frontChecksum, rearChecksum).filter { it.isNotEmpty() }.joinToString(" / ")

    val isExact40Bytes: Boolean get() = byteLength == 40
    val hasValidVersions: Boolean get() = frontVersion.isNotEmpty() || rearVersion.isNotEmpty()
}

data class InverterTelemetry(
    // Identity & decoder validity flags (PAB500W3V2M_Iset)
    val espName: String?,
    val espVersion: String?,
    val inverterValid: Boolean?,
    val dcValid: Boolean?,
    val pvValid: Boolean?,
    val delFlag: Int?,
    val saveFlag: Int?,

    // AC Output & Bus (Frame 0x55)
    val vAcVolts: Double,
    val iAcAmps: Double,
    val vDcVolts: Double,
    val fOutHz: Double,
    val powerWatts: Double,
    val powerDisplayRaw: Double,
    val loadPercent: Double,

    // Grid & H-Bridge (Frame 0x55)
    val gridVacVolts: Double,
    val gridIacAmps: Double,
    val gridFreqHz: Double,
    val facVolts: Double,
    val hBridgeCurrentAmps: Double,

    // Battery & PV (Frame 0x56)
    val vBatVolts: Double,
    val iBatAmps: Double,
    val busFeedback: Int?,
    val runtimeSeconds: Int?,
    val socBatPercent: Double,
    val vpvVolts: Double,
    val vpvoVolts: Double?,
    val ipvoAmps: Double?,
    val vmpptVolts: Double?,
    val ppvWatts: Double,

    // Thermals (°C)
    val tempBatteryC: Int?,
    val tempIgbtC: Int,
    val tempPcbC: Int?,
    val tempDcC: Int?,
    val tempPvC: Int?,

    // Operating State & Faults
    val dcState: DcStateFlags,
    val errorCode: Int,
    val err2dcCode: Int,
    val err3pvCode: Int,
    val faults: List<InverterFault>,

    // Diagnostics & Metadata
    val rawJson: String,
    val prettyJson: String,
    val verificationRows: List<RawFieldVerification>,
    val legacyKeys: Map<String, String>,
    val extraKeys: Map<String, String>,
    val fetchedAtEpochMs: Long,
    val latencyMs: Long,
    val isSimulated: Boolean = false
) {
    val hasFault: Boolean get() = faults.isNotEmpty()

    /** Primary secondary temperature reading: TempBattery if present, else PCB temp (T_pcb_1). */
    val secondaryTempC: Int get() = tempBatteryC ?: tempPcbC ?: tempDcC ?: 0
    val secondaryTempLabel: String
        get() = when {
            tempBatteryC != null -> "Battery"
            tempPcbC != null -> "PCB"
            tempDcC != null -> "DC Stage"
            else -> "N/A"
        }

    val allFramesValid: Boolean
        get() = (inverterValid ?: true) && (dcValid ?: true) && (pvValid ?: true)
}

object InverterParser {

    fun parseVersion(rawText: String): InverterVersionInfo {
        val bytes = rawText.toByteArray(Charsets.UTF_8)
        val front = sliceSafe(rawText, 0, 10)
        val rear = sliceSafe(rawText, 10, 20)
        val frontCsum = sliceSafe(rawText, 20, 30)
        val rearCsum = sliceSafe(rawText, 30, 40)
        return InverterVersionInfo(
            rawText = rawText,
            frontVersion = front,
            rearVersion = rear,
            frontChecksum = frontCsum,
            rearChecksum = rearCsum,
            byteLength = bytes.size
        )
    }

    private fun sliceSafe(text: String, start: Int, endExclusive: Int): String {
        if (text.length <= start) return ""
        return text.substring(start, minOf(endExclusive, text.length))
            .trimEnd('\u0000', ' ', '\r', '\n')
    }

    private val jsonFormat = Json {
        isLenient = true
        prettyPrint = true
    }

    fun parseCurrentParams(
        rawJson: String,
        fetchedAtEpochMs: Long = System.currentTimeMillis(),
        latencyMs: Long = 0L,
        isSimulated: Boolean = false
    ): InverterTelemetry {
        val json = jsonFormat.parseToJsonElement(rawJson).jsonObject

        fun readDoubleOpt(key: String): Pair<Double?, String?> {
            val elem = json[key] ?: return null to null
            if (elem is JsonNull) return null to null
            val prim = elem as? JsonPrimitive ?: return null to elem.toString()
            return prim.doubleOrNull to prim.content
        }

        fun readIntOpt(key: String): Pair<Int?, String?> {
            val elem = json[key] ?: return null to null
            if (elem is JsonNull) return null to null
            val prim = elem as? JsonPrimitive ?: return null to elem.toString()
            val num = prim.intOrNull ?: prim.doubleOrNull?.toInt()
            return num to prim.content
        }

        fun readStringOpt(key: String): String? {
            val elem = json[key] ?: return null
            if (elem is JsonNull) return null
            return (elem as? JsonPrimitive)?.content ?: elem.toString()
        }

        fun readBoolOpt(key: String): Boolean? {
            val elem = json[key] ?: return null
            if (elem is JsonNull) return null
            val prim = elem as? JsonPrimitive ?: return null
            return prim.booleanOrNull ?: when (prim.content.lowercase()) {
                "true", "1" -> true
                "false", "0" -> false
                else -> null
            }
        }

        val espName = readStringOpt("ESP_name")
        val espVersion = readStringOpt("ESP_version")
        val inverterValid = readBoolOpt("inverter_valid")
        val dcValid = readBoolOpt("dc_valid")
        val pvValid = readBoolOpt("pv_valid")
        val (delFlag, _) = readIntOpt("Del_Flag")
        val (saveFlag, _) = readIntOpt("Save_Flag")

        val (vAcRaw, vAcStr) = readDoubleOpt("V_ac")
        val (iAcRaw, iAcStr) = readDoubleOpt("I_ac")
        val (vDcRaw, vDcStr) = readDoubleOpt("V_dc")
        val (fOutRaw, fOutStr) = readDoubleOpt("Fout")
        val (powerRaw, powerStr) = readDoubleOpt("Power")
        val (powerDisplayRaw, powerDisplayStr) = readDoubleOpt("Power_display")

        val (vacRaw, vacStr) = readDoubleOpt("Vac")
        val (gridIacRaw, gridIacStr) = readDoubleOpt("Iac")
        val (gridFreqRaw, gridFreqStr) = readDoubleOpt("PllAmplitude")
        val (facRaw, _) = readDoubleOpt("Fac")
        val (hBridgeRaw, _) = readDoubleOpt("HBridgeCurrent")

        val (vBatRaw, vBatStr) = readDoubleOpt("V_bat")
        val (iBatRaw, iBatStr) = readDoubleOpt("I_bat")
        val (busFb, _) = readIntOpt("BusFeedback")
        val (runtimeSec, runtimeStr) = readIntOpt("RuntimeSeconds")
        val (socBatRaw, socBatStr) = readDoubleOpt("Soc_bat")

        val (vpviRaw, vpviStr) = readDoubleOpt("Vpvi")
        val (vpvoRaw, _) = readDoubleOpt("Vpvo")
        val (ipvoRaw, _) = readDoubleOpt("Ipvo")
        val (vmpptRaw, _) = readDoubleOpt("Vmppt")
        val (ppvoRaw, ppvoStr) = readDoubleOpt("Ppvo")

        val (tempBat, tempBatStr) = readIntOpt("TempBattery")
        val (tempIgbt, tempIgbtStr) = readIntOpt("Tigbt")
        val (tempPcb, tempPcbStr) = readIntOpt("T_pcb_1")
        val (tempDc, _) = readIntOpt("TempDC")
        val (tempPv, _) = readIntOpt("TempPV")

        val (dcStateRaw, dcStateStr) = readIntOpt("DCState")
        val (errorCode, errorStr) = readIntOpt("Error")
        val (err2dcCode, err2dcStr) = readIntOpt("Err2dc")
        val (err3pvCode, err3pvStr) = readIntOpt("Err3pv")

        val vAc = (vAcRaw ?: 0.0) / 10.0
        val iAc = (iAcRaw ?: 0.0) / 100.0
        val vDc = (vDcRaw ?: 0.0) / 10.0
        val fOut = (fOutRaw ?: 0.0) / 100.0
        val power = powerRaw ?: 0.0
        val powerDisplay = powerDisplayRaw ?: 0.0
        val loadPct = powerDisplay / 5.0

        val gridVac = (vacRaw ?: 0.0) / 10.0
        val gridIac = (gridIacRaw ?: 0.0) / 100.0
        val gridFreq = (gridFreqRaw ?: 0.0) / 100.0
        val facVolts = (facRaw ?: 0.0) / 10.0
        val hBridge = (hBridgeRaw ?: 0.0) / 100.0

        val vBat = (vBatRaw ?: 0.0) / 100.0
        val iBat = (iBatRaw ?: 0.0) / 100.0
        val socBat = (socBatRaw ?: 0.0) / 10.0

        val vpv = (vpviRaw ?: 0.0) / 10.0
        val vpvo = vpvoRaw?.div(10.0)
        val ipvo = ipvoRaw?.div(10.0)
        val vmppt = vmpptRaw?.div(10.0)
        val ppv = ppvoRaw ?: 0.0

        val dcFlags = DcStateFlags.fromU16(dcStateRaw ?: 0)
        val err0 = errorCode ?: 0
        val err2 = err2dcCode ?: 0
        val err3 = err3pvCode ?: 0
        val faults = decodeFaults(err0, err2, err3)

        val primaryKnownKeys = setOf(
            "ESP_name", "ESP_version", "inverter_valid", "dc_valid", "pv_valid",
            "Del_Flag", "Save_Flag",
            "V_ac", "I_ac", "V_dc", "Fout", "Power", "Power_display",
            "Vac", "Iac", "PllAmplitude", "Fac", "HBridgeCurrent",
            "V_bat", "I_bat", "BusFeedback", "RuntimeSeconds", "Soc_bat",
            "Vpvi", "Vpvo", "Ipvo", "Vmppt", "Ppvo",
            "TempBattery", "Tigbt", "T_pcb_1", "TempDC", "TempPV",
            "DCState", "Error", "Err2dc", "Err3pv"
        )
        // Legacy fields retained in JSON by firmware but not updated by 0x55/0x56 decoders (PDF Section 3)
        val legacyKeySet = setOf(
            "P_rd", "V_12", "V2g_id", "Soc_set", "Cp_v",
            "State", "Error_1", "Error_2", "Channel"
        )

        val legacyKeys = buildMap {
            for ((k, v) in json) {
                if (k in legacyKeySet) {
                    put(k, (v as? JsonPrimitive)?.content ?: v.toString())
                }
            }
        }

        val extraKeys = buildMap {
            for ((k, v) in json) {
                if (k !in primaryKnownKeys && k !in legacyKeySet) {
                    val valueStr = when (v) {
                        is JsonNull -> "null"
                        is JsonPrimitive -> v.content
                        else -> v.toString()
                    }
                    put(k, valueStr)
                }
            }
        }

        val verificationRows = buildList {
            add(RawFieldVerification("V_ac", "AC Output Voltage", vAcStr ?: "MISSING", "V_ac / 10", "%.1f V".format(vAc), vAcStr == null))
            add(RawFieldVerification("I_ac", "AC Output Current", iAcStr ?: "MISSING", "I_ac / 100", "%.2f A".format(iAc), iAcStr == null))
            if (vDcStr != null) {
                add(RawFieldVerification("V_dc", "DC Bus Voltage", vDcStr, "V_dc / 10", "%.1f V".format(vDc), false))
            }
            add(RawFieldVerification("Fout", "AC Output Freq", fOutStr ?: "MISSING", "Fout / 100", "%.2f Hz".format(fOut), fOutStr == null))
            add(RawFieldVerification("Power", "Active Load Power", powerStr ?: "MISSING", "Power (direct)", "%.0f W".format(power), powerStr == null))
            add(RawFieldVerification("Power_display", "Load Percentage", powerDisplayStr ?: "MISSING", "Power_display / 5", "%.1f %%".format(loadPct), powerDisplayStr == null))
            add(RawFieldVerification("V_bat", "Battery Voltage", vBatStr ?: "MISSING", "V_bat / 100", "%.2f V".format(vBat), vBatStr == null))
            add(RawFieldVerification("I_bat", "Battery Current", iBatStr ?: "MISSING", "I_bat / 100", "%.2f A".format(iBat), iBatStr == null))
            add(RawFieldVerification("Soc_bat", "Battery SOC", socBatStr ?: "MISSING", "Soc_bat / 10", "%.1f %%".format(socBat), socBatStr == null))
            add(RawFieldVerification("Vpvi", "Solar PV Voltage", vpviStr ?: "MISSING", "Vpvi / 10", "%.1f V".format(vpv), vpviStr == null))
            add(RawFieldVerification("Ppvo", "Solar PV Power", ppvoStr ?: "MISSING", "Ppvo (direct)", "%.0f W".format(ppv), ppvoStr == null))
            add(RawFieldVerification("Vac", "Grid Input Voltage", vacStr ?: "MISSING", "Vac / 10", "%.1f V".format(gridVac), vacStr == null))
            if (gridIacStr != null) {
                add(RawFieldVerification("Iac", "Grid Input Current", gridIacStr, "Iac / 100", "%.2f A".format(gridIac), false))
            }
            if (gridFreqStr != null) {
                add(RawFieldVerification("PllAmplitude", "Grid Input Freq", gridFreqStr, "PllAmplitude / 100", "%.2f Hz".format(gridFreq), false))
            }
            if (tempBatStr != null) {
                add(RawFieldVerification("TempBattery", "Battery Temp", tempBatStr, "Signed I8", "$tempBat °C", false))
            }
            if (tempPcbStr != null) {
                add(RawFieldVerification("T_pcb_1", "PCB Temp", tempPcbStr, "Signed I8", "$tempPcb °C", false))
            }
            add(RawFieldVerification("Tigbt", "IGBT Temp", tempIgbtStr ?: "MISSING", "Signed I8", "${tempIgbt ?: 0} °C", tempIgbtStr == null))
            if (runtimeStr != null) {
                add(RawFieldVerification("RuntimeSeconds", "Controller Runtime", runtimeStr, "U16 seconds", "${runtimeSec ?: 0} s", false))
            }
            add(
                RawFieldVerification(
                    "DCState",
                    "Operating Mode U16",
                    dcStateStr ?: "MISSING",
                    "Bitmask (${dcFlags.hexString})",
                    dcFlags.activeLabels.ifEmpty { listOf("Idle / Standby") }.joinToString(", "),
                    dcStateStr == null
                )
            )
            add(RawFieldVerification("Error", "AC / System Fault", errorStr ?: "MISSING", "0 = Normal", if (err0 == 0) "0 (Normal)" else "FAULT ($err0)", errorStr == null))
            add(RawFieldVerification("Err2dc", "DC Stage Fault", err2dcStr ?: "MISSING", "0 = Normal", if (err2 == 0) "0 (Normal)" else "FAULT ($err2)", err2dcStr == null))
            add(RawFieldVerification("Err3pv", "Solar PV Fault", err3pvStr ?: "MISSING", "0 = Normal", if (err3 == 0) "0 (Normal)" else "FAULT ($err3)", err3pvStr == null))
        }

        val prettyJson = runCatching { jsonFormat.encodeToString(JsonObject.serializer(), json) }.getOrDefault(rawJson)

        return InverterTelemetry(
            espName = espName,
            espVersion = espVersion,
            inverterValid = inverterValid,
            dcValid = dcValid,
            pvValid = pvValid,
            delFlag = delFlag,
            saveFlag = saveFlag,
            vAcVolts = vAc,
            iAcAmps = iAc,
            vDcVolts = vDc,
            fOutHz = fOut,
            powerWatts = power,
            powerDisplayRaw = powerDisplay,
            loadPercent = loadPct,
            gridVacVolts = gridVac,
            gridIacAmps = gridIac,
            gridFreqHz = gridFreq,
            facVolts = facVolts,
            hBridgeCurrentAmps = hBridge,
            vBatVolts = vBat,
            iBatAmps = iBat,
            busFeedback = busFb,
            runtimeSeconds = runtimeSec,
            socBatPercent = socBat,
            vpvVolts = vpv,
            vpvoVolts = vpvo,
            ipvoAmps = ipvo,
            vmpptVolts = vmppt,
            ppvWatts = ppv,
            tempBatteryC = tempBat,
            tempIgbtC = tempIgbt ?: 0,
            tempPcbC = tempPcb,
            tempDcC = tempDc,
            tempPvC = tempPv,
            dcState = dcFlags,
            errorCode = err0,
            err2dcCode = err2,
            err3pvCode = err3,
            faults = faults,
            rawJson = rawJson,
            prettyJson = prettyJson,
            verificationRows = verificationRows,
            legacyKeys = legacyKeys,
            extraKeys = extraKeys,
            fetchedAtEpochMs = fetchedAtEpochMs,
            latencyMs = latencyMs,
            isSimulated = isSimulated
        )
    }

    fun decodeFaults(errorCode: Int, err2dcCode: Int, err3pvCode: Int): List<InverterFault> = buildList {
        if (errorCode != 0) {
            add(
                InverterFault(
                    registerName = "Error",
                    code = errorCode,
                    title = "AC / Inverter Fault (Code $errorCode)",
                    detail = "Non-zero AC/system fault reported by rear stage (0x${errorCode.toString(16).uppercase()}). Check AC load, output short/overload, or bus voltage."
                )
            )
        }
        if (err2dcCode != 0) {
            add(
                InverterFault(
                    registerName = "Err2dc",
                    code = err2dcCode,
                    title = "DC-DC / Battery Stage Fault (Code $err2dcCode)",
                    detail = "Non-zero DC stage fault (0x${err2dcCode.toString(16).uppercase()}). Inspect battery terminals, low/high DC voltage, or IGBT thermal state."
                )
            )
        }
        if (err3pvCode != 0) {
            add(
                InverterFault(
                    registerName = "Err3pv",
                    code = err3pvCode,
                    title = "Solar PV MPPT Fault (Code $err3pvCode)",
                    detail = "Non-zero PV stage fault (0x${err3pvCode.toString(16).uppercase()}). Inspect solar array Voc/polarity and MPPT input."
                )
            )
        }
    }
}
