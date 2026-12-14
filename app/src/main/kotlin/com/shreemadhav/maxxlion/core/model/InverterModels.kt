package com.shreemadhav.maxxlion.core.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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
    val checksums: String,
    val byteLength: Int
) {
    val isExact40Bytes: Boolean get() = byteLength == 40
}

data class InverterTelemetry(
    val vAcVolts: Double,
    val iAcAmps: Double,
    val fOutHz: Double,
    val powerWatts: Double,
    val powerDisplayRaw: Double,
    val loadPercent: Double,
    val vBatVolts: Double,
    val iBatAmps: Double,
    val socBatPercent: Double,
    val vpvVolts: Double,
    val ppvWatts: Double,
    val gridVacVolts: Double,
    val tempBatteryC: Int,
    val tempIgbtC: Int,
    val dcState: DcStateFlags,
    val errorCode: Int,
    val err2dcCode: Int,
    val err3pvCode: Int,
    val faults: List<InverterFault>,
    val rawJson: String,
    val prettyJson: String,
    val verificationRows: List<RawFieldVerification>,
    val extraKeys: Map<String, String>,
    val fetchedAtEpochMs: Long,
    val latencyMs: Long,
    val isSimulated: Boolean = false
) {
    val hasFault: Boolean get() = faults.isNotEmpty()
}

object InverterParser {

    fun parseVersion(rawText: String): InverterVersionInfo {
        val bytes = rawText.toByteArray(Charsets.UTF_8)
        val front = sliceSafe(rawText, 0, 10)
        val rear = sliceSafe(rawText, 10, 20)
        val checksums = sliceSafe(rawText, 20, 40)
        return InverterVersionInfo(
            rawText = rawText,
            frontVersion = front,
            rearVersion = rear,
            checksums = checksums,
            byteLength = bytes.size
        )
    }

    private fun sliceSafe(text: String, start: Int, endExclusive: Int): String {
        if (text.length <= start) return ""
        return text.substring(start, minOf(endExclusive, text.length)).trimEnd('\u0000', ' ', '\r', '\n')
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

        fun readDouble(key: String): Pair<Double, String?> {
            val elem = json[key] ?: return 0.0 to null
            if (elem is JsonNull) return 0.0 to null
            val prim = elem as? JsonPrimitive ?: return 0.0 to elem.toString()
            val str = prim.content
            val num = prim.doubleOrNull ?: 0.0
            return num to str
        }

        fun readInt(key: String): Pair<Int, String?> {
            val elem = json[key] ?: return 0 to null
            if (elem is JsonNull) return 0 to null
            val prim = elem as? JsonPrimitive ?: return 0 to elem.toString()
            val str = prim.content
            val num = prim.intOrNull ?: prim.doubleOrNull?.toInt() ?: 0
            return num to str
        }

        val (vAcRaw, vAcStr) = readDouble("V_ac")
        val (iAcRaw, iAcStr) = readDouble("I_ac")
        val (fOutRaw, fOutStr) = readDouble("Fout")
        val (powerRaw, powerStr) = readDouble("Power")
        val (powerDisplayRaw, powerDisplayStr) = readDouble("Power_display")
        val (vBatRaw, vBatStr) = readDouble("V_bat")
        val (iBatRaw, iBatStr) = readDouble("I_bat")
        val (socBatRaw, socBatStr) = readDouble("Soc_bat")
        val (vpviRaw, vpviStr) = readDouble("Vpvi")
        val (ppvoRaw, ppvoStr) = readDouble("Ppvo")
        val (vacRaw, vacStr) = readDouble("Vac")
        val (tempBat, tempBatStr) = readInt("TempBattery")
        val (tempIgbt, tempIgbtStr) = readInt("Tigbt")
        val (dcStateRaw, dcStateStr) = readInt("DCState")
        val (errorCode, errorStr) = readInt("Error")
        val (err2dcCode, err2dcStr) = readInt("Err2dc")
        val (err3pvCode, err3pvStr) = readInt("Err3pv")

        val vAc = vAcRaw / 10.0
        val iAc = iAcRaw / 100.0
        val fOut = fOutRaw / 100.0
        val loadPct = powerDisplayRaw / 5.0
        val vBat = vBatRaw / 100.0
        val iBat = iBatRaw / 100.0
        val socBat = socBatRaw / 10.0
        val vpv = vpviRaw / 10.0
        val gridVac = vacRaw / 10.0
        val dcFlags = DcStateFlags.fromU16(dcStateRaw)

        val faults = decodeFaults(errorCode, err2dcCode, err3pvCode)

        val knownKeys = setOf(
            "V_ac", "I_ac", "Fout", "Power", "Power_display",
            "V_bat", "I_bat", "Soc_bat", "Vpvi", "Ppvo", "Vac",
            "TempBattery", "Tigbt", "DCState", "Error", "Err2dc", "Err3pv"
        )
        val extraKeys = buildMap {
            for ((k, v) in json) {
                if (k !in knownKeys) {
                    val valueStr = when (v) {
                        is JsonNull -> "null"
                        is JsonPrimitive -> v.content
                        else -> v.toString()
                    }
                    put(k, valueStr)
                }
            }
        }

        val verificationRows = listOf(
            RawFieldVerification("V_ac", "AC Output Voltage", vAcStr ?: "MISSING", "V_ac / 10", "%.1f V".format(vAc), vAcStr == null),
            RawFieldVerification("I_ac", "AC Output Current", iAcStr ?: "MISSING", "I_ac / 100", "%.2f A".format(iAc), iAcStr == null),
            RawFieldVerification("Fout", "AC Output Freq", fOutStr ?: "MISSING", "Fout / 100", "%.2f Hz".format(fOut), fOutStr == null),
            RawFieldVerification("Power", "Active Load Power", powerStr ?: "MISSING", "Power (direct)", "%.0f W".format(powerRaw), powerStr == null),
            RawFieldVerification("Power_display", "Load Percentage", powerDisplayStr ?: "MISSING", "Power_display / 5", "%.1f %%".format(loadPct), powerDisplayStr == null),
            RawFieldVerification("V_bat", "Battery Voltage", vBatStr ?: "MISSING", "V_bat / 100", "%.2f V".format(vBat), vBatStr == null),
            RawFieldVerification("I_bat", "Battery Current", iBatStr ?: "MISSING", "I_bat / 100", "%.2f A".format(iBat), iBatStr == null),
            RawFieldVerification("Soc_bat", "Battery SOC", socBatStr ?: "MISSING", "Soc_bat / 10", "%.1f %%".format(socBat), socBatStr == null),
            RawFieldVerification("Vpvi", "Solar PV Voltage", vpviStr ?: "MISSING", "Vpvi / 10", "%.1f V".format(vpv), vpviStr == null),
            RawFieldVerification("Ppvo", "Solar PV Power", ppvoStr ?: "MISSING", "Ppvo (direct)", "%.0f W".format(ppvoRaw), ppvoStr == null),
            RawFieldVerification("Vac", "Grid Input Voltage", vacStr ?: "MISSING", "Vac / 10", "%.1f V".format(gridVac), vacStr == null),
            RawFieldVerification("TempBattery", "Battery Temp", tempBatStr ?: "MISSING", "Signed int", "$tempBat °C", tempBatStr == null),
            RawFieldVerification("Tigbt", "IGBT Temp", tempIgbtStr ?: "MISSING", "Signed int", "$tempIgbt °C", tempIgbtStr == null),
            RawFieldVerification(
                "DCState",
                "Operating Mode U16",
                dcStateStr ?: "MISSING",
                "Bitmask (${dcFlags.hexString})",
                dcFlags.activeLabels.ifEmpty { listOf("Idle / Standby") }.joinToString(", "),
                dcStateStr == null
            ),
            RawFieldVerification("Error", "AC / System Fault", errorStr ?: "MISSING", "0 = Normal", if (errorCode == 0) "0 (Normal)" else "FAULT ($errorCode)", errorStr == null),
            RawFieldVerification("Err2dc", "DC Stage Fault", err2dcStr ?: "MISSING", "0 = Normal", if (err2dcCode == 0) "0 (Normal)" else "FAULT ($err2dcCode)", err2dcStr == null),
            RawFieldVerification("Err3pv", "Solar PV Fault", err3pvStr ?: "MISSING", "0 = Normal", if (err3pvCode == 0) "0 (Normal)" else "FAULT ($err3pvCode)", err3pvStr == null)
        )

        val prettyJson = runCatching { jsonFormat.encodeToString(JsonObject.serializer(), json) }.getOrDefault(rawJson)

        return InverterTelemetry(
            vAcVolts = vAc,
            iAcAmps = iAc,
            fOutHz = fOut,
            powerWatts = powerRaw,
            powerDisplayRaw = powerDisplayRaw,
            loadPercent = loadPct,
            vBatVolts = vBat,
            iBatAmps = iBat,
            socBatPercent = socBat,
            vpvVolts = vpv,
            ppvWatts = ppvoRaw,
            gridVacVolts = gridVac,
            tempBatteryC = tempBat,
            tempIgbtC = tempIgbt,
            dcState = dcFlags,
            errorCode = errorCode,
            err2dcCode = err2dcCode,
            err3pvCode = err3pvCode,
            faults = faults,
            rawJson = rawJson,
            prettyJson = prettyJson,
            verificationRows = verificationRows,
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
