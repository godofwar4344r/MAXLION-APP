package com.shreemadhav.maxxlion.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolParsersTest {

    @Test
    fun `inverter scaling and dcstate bitmap match hardware spec`() {
        val raw = """
            {
              "V_ac": 2305,
              "I_ac": 215,
              "Fout": 5002,
              "Power": 485,
              "Power_display": 485,
              "V_bat": 1312,
              "I_bat": -1250,
              "Soc_bat": 785,
              "Vpvi": 392,
              "Ppvo": 310,
              "Vac": 2240,
              "TempBattery": -5,
              "Tigbt": 47,
              "DCState": 24589,
              "Error": 0,
              "Err2dc": 3,
              "Err3pv": 0
            }
        """.trimIndent()
        // DCState 24589 = 0x600D = bit0(1) + bit2(4) + bit3(8) + bit13(8192) + bit14(16384)

        val t = InverterParser.parseCurrentParams(raw)

        assertEquals(230.5, t.vAcVolts, 0.001)
        assertEquals(2.15, t.iAcAmps, 0.001)
        assertEquals(50.02, t.fOutHz, 0.001)
        assertEquals(485.0, t.powerWatts, 0.001)
        assertEquals(97.0, t.loadPercent, 0.001)
        assertEquals(13.12, t.vBatVolts, 0.001)
        assertEquals(-12.50, t.iBatAmps, 0.001)
        assertEquals(78.5, t.socBatPercent, 0.001)
        assertEquals(39.2, t.vpvVolts, 0.001)
        assertEquals(310.0, t.ppvWatts, 0.001)
        assertEquals(224.0, t.gridVacVolts, 0.001)
        assertEquals(-5, t.tempBatteryC)
        assertEquals(47, t.tempIgbtC)

        assertTrue(t.dcState.isInverter)
        assertFalse(t.dcState.isBypass)
        assertTrue(t.dcState.isGridCharging)
        assertTrue(t.dcState.isPvCharging)
        assertTrue(t.dcState.isAutoMode)
        assertTrue(t.dcState.isUpsMode)

        assertTrue(t.hasFault)
        assertEquals(1, t.faults.size)
        assertEquals("Err2dc", t.faults.first().registerName)
    }

    @Test
    fun `read_version 40 byte text slices front rear and checksums`() {
        val text = "FRONT_V1.2" + "REAR_V3.45" + "CSUM_0123456789ABCDE"
        val ver = InverterParser.parseVersion(text)

        assertEquals(40, ver.byteLength)
        assertTrue(ver.isExact40Bytes)
        assertEquals("FRONT_V1.2", ver.frontVersion)
        assertEquals("REAR_V3.45", ver.rearVersion)
        assertEquals("CSUM_0123456789ABCDE", ver.checksums)
    }

    @Test
    fun `jbd basic info and cell frame checksum and parsing`() {
        // Build valid JBD 0x03 response (25 bytes payload: 23 fixed + 2 bytes for 1 NTC)
        val payload = ByteArray(25)
        // Pack V = 1340 -> 13.40V (0x053C)
        payload[0] = 0x05; payload[1] = 0x3C
        // Current = -500 -> -5.00A (0xFE0C)
        payload[2] = 0xFE.toByte(); payload[3] = 0x0C
        // Rem cap = 8000 (80.00Ah), Nom cap = 10000 (100.00Ah)
        payload[4] = 0x1F; payload[5] = 0x40
        payload[6] = 0x27; payload[7] = 0x10
        // Cycles = 15
        payload[8] = 0x00; payload[9] = 0x0F
        // Protection bits (offset 16..17) = 0x0001 (Cell Overvoltage)
        payload[16] = 0x00; payload[17] = 0x01
        // SOC (offset 19) = 80%
        payload[19] = 80
        // Cells (offset 21) = 4, NTCs (offset 22) = 1
        payload[21] = 4
        payload[22] = 1
        // Temp = 2981 (25.0C -> 2731 + 250 = 2981 = 0x0BA5)
        payload[23] = 0x0B; payload[24] = 0xA5.toByte()

        val frame = buildJbdFrame(cmd = 0x03, payload = payload)
        val parsed = JbdBmsParser.parseBasicInfo(frame)
        assertNotNull(parsed)
        assertEquals(13.40, parsed!!.packVoltageV, 0.001)
        assertEquals(-5.00, parsed.currentA, 0.001)
        assertEquals(80, parsed.socPercent)
        assertEquals(15, parsed.cycles)
        assertEquals(listOf("Cell Overvoltage"), parsed.protectionDescriptions)
        assertEquals(25.0, parsed.temperaturesC.first(), 0.05)

        // 4S cell voltages: 3320, 3321, 3319, 3322 mV
        val cellPayload = byteArrayOf(
            0x0C, 0xF8.toByte(),
            0x0C, 0xF9.toByte(),
            0x0C, 0xF7.toByte(),
            0x0C, 0xFA.toByte()
        )
        val cellFrame = buildJbdFrame(cmd = 0x04, payload = cellPayload)
        val cells = JbdBmsParser.parseCellVoltages(cellFrame)
        assertEquals(listOf(3320, 3321, 3319, 3322), cells)
    }

    @Test
    fun `daly 13 byte request and 0x90 response parse cleanly`() {
        val req = DalyBmsParser.buildRequestFrame(0x90)
        assertEquals(13, req.size)
        assertTrue(DalyBmsParser.verifyFrame(req))

        // Mock 0x90 response: V=256 (25.6V), Current raw = 30150 (+15.0A), SOC = 920 (92.0%)
        val resp = ByteArray(13)
        resp[0] = 0xA5.toByte()
        resp[1] = 0x01
        resp[2] = 0x90.toByte()
        resp[3] = 0x08
        resp[4] = 0x01; resp[5] = 0x00 // 256 -> 25.6V
        resp[8] = 0x75; resp[9] = 0xC6.toByte() // 30150
        resp[10] = 0x03; resp[11] = 0x98.toByte() // 920
        var sum = 0
        for (i in 0..11) sum += (resp[i].toInt() and 0xFF)
        resp[12] = (sum and 0xFF).toByte()

        val summary = DalyBmsParser.parse0x90(resp)
        assertNotNull(summary)
        assertEquals(25.6, summary!!.packVoltageV, 0.01)
        assertEquals(15.0, summary.currentA, 0.01)
        assertEquals(92.0, summary.socPercent, 0.01)
    }

    @Test
    fun `ble prefix filter matches spec prefixes`() {
        assertTrue(BleBmsUuids.matchesAllowedPrefix("MAXXLION_12V100"))
        assertTrue(BleBmsUuids.matchesAllowedPrefix("xiaoxiang_bms"))
        assertTrue(BleBmsUuids.matchesAllowedPrefix("JBD-UP16S"))
        assertTrue(BleBmsUuids.matchesAllowedPrefix("DL-48100"))
        assertFalse(BleBmsUuids.matchesAllowedPrefix("JBL_Speaker"))
    }

    private fun buildJbdFrame(cmd: Int, payload: ByteArray): ByteArray {
        val frame = ByteArray(payload.size + 7)
        frame[0] = 0xDD.toByte()
        frame[1] = cmd.toByte()
        frame[2] = 0x00 // OK
        frame[3] = payload.size.toByte()
        System.arraycopy(payload, 0, frame, 4, payload.size)
        var sum = 0
        for (i in 2 until 4 + payload.size) {
            sum += (frame[i].toInt() and 0xFF)
        }
        val csum = (sum.inv() + 1) and 0xFFFF
        frame[4 + payload.size] = ((csum shr 8) and 0xFF).toByte()
        frame[5 + payload.size] = (csum and 0xFF).toByte()
        frame[6 + payload.size] = 0x77
        return frame
    }
}
