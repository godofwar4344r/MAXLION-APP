package com.shreemadhav.maxxlion.core.model

import java.util.UUID

enum class BmsProtocolType(val displayName: String) {
    JBD("JBD (Xiaoxiang)"),
    DALY("Daly Smart BMS"),
    UNKNOWN("Unknown BLE BMS")
}

object BleBmsUuids {
    val ALLOWED_NAME_PREFIXES = listOf("MAXXLION_", "xiaoxiang", "JBD", "DL-")

    val JBD_SERVICE: UUID = UUID.fromString("0000ff00-0000-1000-8000-00805f9b34fb")
    val JBD_NOTIFY_RX: UUID = UUID.fromString("0000ff01-0000-1000-8000-00805f9b34fb")
    val JBD_WRITE_TX: UUID = UUID.fromString("0000ff02-0000-1000-8000-00805f9b34fb")

    val DALY_SERVICE: UUID = UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb")
    val DALY_NOTIFY_RX: UUID = UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb")
    val DALY_WRITE_TX: UUID = UUID.fromString("0000fff2-0000-1000-8000-00805f9b34fb")

    val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    val JBD_CMD_BASIC_INFO = byteArrayOf(0xDD.toByte(), 0xA5.toByte(), 0x03, 0x00, 0xFF.toByte(), 0xFD.toByte(), 0x77)
    val JBD_CMD_CELL_VOLTAGES = byteArrayOf(0xDD.toByte(), 0xA5.toByte(), 0x04, 0x00, 0xFF.toByte(), 0xFC.toByte(), 0x77)

    fun matchesAllowedPrefix(deviceName: String?): Boolean {
        if (deviceName.isNullOrBlank()) return false
        return ALLOWED_NAME_PREFIXES.any { prefix ->
            deviceName.startsWith(prefix, ignoreCase = true)
        }
    }

    fun inferProtocolFromName(deviceName: String?): BmsProtocolType {
        if (deviceName.isNullOrBlank()) return BmsProtocolType.UNKNOWN
        return when {
            deviceName.startsWith("DL-", ignoreCase = true) -> BmsProtocolType.DALY
            deviceName.startsWith("JBD", ignoreCase = true) ||
                deviceName.startsWith("xiaoxiang", ignoreCase = true) -> BmsProtocolType.JBD
            else -> BmsProtocolType.UNKNOWN // Resolved via GATT service discovery (0xFF00 vs 0xFFF0)
        }
    }
}

data class DiscoveredBmsDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val protocolHint: BmsProtocolType,
    val isSimulated: Boolean = false
)

data class BatteryTelemetry(
    val deviceName: String,
    val address: String,
    val protocol: BmsProtocolType,
    val packVoltageV: Double,
    val currentA: Double,
    val socPercent: Int,
    val cycles: Int,
    val temperaturesC: List<Double>,
    val cellVoltagesMv: List<Int>,
    val protectionFlagsRaw: Int,
    val protectionDescriptions: List<String>,
    val rawFramesHex: List<String>,
    val updatedAtEpochMs: Long,
    val isSimulated: Boolean = false
) {
    val minCellMv: Int? get() = cellVoltagesMv.minOrNull()
    val maxCellMv: Int? get() = cellVoltagesMv.maxOrNull()
    val deltaMv: Int? get() = if (cellVoltagesMv.isNotEmpty()) (maxCellMv!! - minCellMv!!) else null
}

object JbdBmsParser {

    data class BasicInfo(
        val packVoltageV: Double,
        val currentA: Double,
        val remainingCapacityAh: Double,
        val nominalCapacityAh: Double,
        val cycles: Int,
        val protectionBits: Int,
        val protectionDescriptions: List<String>,
        val socPercent: Int,
        val cellCount: Int,
        val temperaturesC: List<Double>
    )

    fun verifyChecksum(frame: ByteArray): Boolean {
        if (frame.size < 7) return false
        if (frame[0] != 0xDD.toByte() || frame.last() != 0x77.toByte()) return false
        val len = frame[3].toInt() and 0xFF
        if (frame.size != len + 7) return false
        var sum = 0
        for (i in 2 until 4 + len) {
            sum += (frame[i].toInt() and 0xFF)
        }
        val expected = ((sum.inv() + 1) and 0xFFFF)
        val actual = ((frame[4 + len].toInt() and 0xFF) shl 8) or (frame[5 + len].toInt() and 0xFF)
        return expected == actual
    }

    fun parseBasicInfo(frame: ByteArray): BasicInfo? {
        if (!verifyChecksum(frame)) return null
        if ((frame[1].toInt() and 0xFF) != 0x03) return null
        val len = frame[3].toInt() and 0xFF
        if (len < 23) return null

        val p = 4
        val rawVoltage = u16(frame, p)
        val rawCurrent = s16(frame, p + 2)
        val remCap = u16(frame, p + 4) * 0.01
        val nomCap = u16(frame, p + 6) * 0.01
        val cycles = u16(frame, p + 8)
        val prot = u16(frame, p + 16)
        val soc = frame[p + 19].toInt() and 0xFF
        val cellCount = frame[p + 21].toInt() and 0xFF
        val ntcCount = frame[p + 22].toInt() and 0xFF

        val temps = buildList {
            for (i in 0 until ntcCount) {
                val offset = p + 23 + i * 2
                if (offset + 1 < 4 + len) {
                    val rawKelvinTenths = u16(frame, offset)
                    add((rawKelvinTenths - 2731) / 10.0)
                }
            }
        }

        return BasicInfo(
            packVoltageV = rawVoltage * 0.01,
            currentA = rawCurrent * 0.01,
            remainingCapacityAh = remCap,
            nominalCapacityAh = nomCap,
            cycles = cycles,
            protectionBits = prot,
            protectionDescriptions = decodeProtectionBits(prot),
            socPercent = soc,
            cellCount = cellCount,
            temperaturesC = temps
        )
    }

    fun parseCellVoltages(frame: ByteArray): List<Int>? {
        if (!verifyChecksum(frame)) return null
        if ((frame[1].toInt() and 0xFF) != 0x04) return null
        val len = frame[3].toInt() and 0xFF
        val count = len / 2
        return buildList(count) {
            for (i in 0 until count) {
                add(u16(frame, 4 + i * 2))
            }
        }
    }

    fun decodeProtectionBits(bits: Int): List<String> {
        val labels = listOf(
            0 to "Cell Overvoltage",
            1 to "Cell Undervoltage",
            2 to "Pack Overvoltage",
            3 to "Pack Undervoltage",
            4 to "Charge Over-Temp",
            5 to "Charge Under-Temp",
            6 to "Discharge Over-Temp",
            7 to "Discharge Under-Temp",
            8 to "Charge Overcurrent",
            9 to "Discharge Overcurrent",
            10 to "Short Circuit",
            11 to "Frontend IC Error",
            12 to "Software Lock MOS"
        )
        return labels.mapNotNull { (bit, name) ->
            if ((bits and (1 shl bit)) != 0) name else null
        }
    }

    private fun u16(b: ByteArray, idx: Int): Int =
        ((b[idx].toInt() and 0xFF) shl 8) or (b[idx + 1].toInt() and 0xFF)

    private fun s16(b: ByteArray, idx: Int): Int {
        val u = u16(b, idx)
        return if (u >= 0x8000) u - 0x10000 else u
    }
}

object DalyBmsParser {

    fun buildRequestFrame(dataId: Int, hostAddress: Int = 0x40): ByteArray {
        val frame = ByteArray(13)
        frame[0] = 0xA5.toByte()
        frame[1] = hostAddress.toByte()
        frame[2] = dataId.toByte()
        frame[3] = 0x08
        var sum = 0
        for (i in 0..11) {
            sum += (frame[i].toInt() and 0xFF)
        }
        frame[12] = (sum and 0xFF).toByte()
        return frame
    }

    fun verifyFrame(frame: ByteArray): Boolean {
        if (frame.size != 13) return false
        if (frame[0] != 0xA5.toByte()) return false
        var sum = 0
        for (i in 0..11) {
            sum += (frame[i].toInt() and 0xFF)
        }
        return (sum and 0xFF) == (frame[12].toInt() and 0xFF)
    }

    data class PackSummary0x90(
        val packVoltageV: Double,
        val currentA: Double,
        val socPercent: Double
    )

    data class MinMaxCell0x91(
        val maxCellMv: Int,
        val maxCellIndex: Int,
        val minCellMv: Int,
        val minCellIndex: Int
    )

    data class CellFrame0x95(
        val frameNumber: Int,
        val cellVoltagesMv: List<Int>
    )

    fun parse0x90(frame: ByteArray): PackSummary0x90? {
        if (!verifyFrame(frame) || (frame[2].toInt() and 0xFF) != 0x90) return null
        val voltage = u16(frame, 4) * 0.1
        // Daly current uses 30000 offset (0.1A resolution): >30000 charge or discharge depending on firmware; standard Daly: (raw - 30000) * 0.1
        val current = (u16(frame, 8) - 30000) * 0.1
        val soc = u16(frame, 10) * 0.1
        return PackSummary0x90(voltage, current, soc)
    }

    fun parse0x91(frame: ByteArray): MinMaxCell0x91? {
        if (!verifyFrame(frame) || (frame[2].toInt() and 0xFF) != 0x91) return null
        return MinMaxCell0x91(
            maxCellMv = u16(frame, 4),
            maxCellIndex = frame[6].toInt() and 0xFF,
            minCellMv = u16(frame, 7),
            minCellIndex = frame[9].toInt() and 0xFF
        )
    }

    fun parse0x95(frame: ByteArray): CellFrame0x95? {
        if (!verifyFrame(frame) || (frame[2].toInt() and 0xFF) != 0x95) return null
        val frameIndex = frame[4].toInt() and 0xFF
        val cells = buildList {
            for (i in 0 until 3) {
                val mv = u16(frame, 5 + i * 2)
                if (mv in 500..5000) add(mv)
            }
        }
        return CellFrame0x95(frameIndex, cells)
    }

    private fun u16(b: ByteArray, idx: Int): Int =
        ((b[idx].toInt() and 0xFF) shl 8) or (b[idx + 1].toInt() and 0xFF)
}

fun ByteArray.toHexString(): String = joinToString(" ") { "%02X".format(it) }
