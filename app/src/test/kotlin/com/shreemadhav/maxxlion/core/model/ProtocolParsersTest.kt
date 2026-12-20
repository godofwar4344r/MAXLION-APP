package com.shreemadhav.maxxlion.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolParsersTest {

    @Test
    fun `inverter scaling and dcstate bitmap match hardware spec`() {
        val raw = """
            {
              "ESP_version": "PAB500W3V2M_0x978F",
              "ESP_name": "PAB500W3V2M_A834F5",
              "inverter_valid": true,
              "dc_valid": true,
              "pv_valid": true,
              "V_ac": 2305,
              "I_ac": 215,
              "V_dc": 4071,
              "Fout": 5002,
              "Power": 485,
              "Power_display": 485,
              "V_bat": 1312,
              "I_bat": -1250,
              "Soc_bat": 785,
              "Vpvi": 392,
              "Ppvo": 310,
              "Vac": 2240,
              "Iac": 120,
              "PllAmplitude": 5001,
              "TempBattery": -5,
              "T_pcb_1": 51,
              "Tigbt": 47,
              "DCState": 24589,
              "Error": 0,
              "Err2dc": 3,
              "Err3pv": 0,
              "Soc_set": 0
            }
        """.trimIndent()
        // DCState 24589 = 0x600D = bit0(1) + bit2(4) + bit3(8) + bit13(8192) + bit14(16384)

        val t = InverterParser.parseCurrentParams(raw)

        assertEquals("PAB500W3V2M_A834F5", t.espName)
        assertEquals("PAB500W3V2M_0x978F", t.espVersion)
        assertEquals(true, t.inverterValid)
        assertEquals(230.5, t.vAcVolts, 0.001)
        assertEquals(2.15, t.iAcAmps, 0.001)
        assertEquals(407.1, t.vDcVolts, 0.001)
        assertEquals(50.02, t.fOutHz, 0.001)
        assertEquals(485.0, t.powerWatts, 0.001)
        assertEquals(97.0, t.loadPercent, 0.001)
        assertEquals(13.12, t.vBatVolts, 0.001)
        assertEquals(-12.50, t.iBatAmps, 0.001)
        assertEquals(78.5, t.socBatPercent, 0.001)
        assertEquals(39.2, t.vpvVolts, 0.001)
        assertEquals(310.0, t.ppvWatts, 0.001)
        assertEquals(224.0, t.gridVacVolts, 0.001)
        assertEquals(1.20, t.gridIacAmps, 0.001)
        assertEquals(50.01, t.gridFreqHz, 0.001)
        assertEquals(-5, t.tempBatteryC)
        assertEquals(51, t.tempPcbC)
        assertEquals(47, t.tempIgbtC)
        assertTrue(t.legacyKeys.containsKey("Soc_set"))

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
    fun `live captured hardware json without TempBattery parses cleanly with T_pcb_1`() {
        val capturedLiveJson = """
            {
              "ESP_version": "PAB500W3V2M_0x978F",
              "ESP_name": "PAB500W3V2M_A834F5",
              "inverter_valid": true,
              "dc_valid": true,
              "pv_valid": true,
              "Power_display": 0,
              "Vac": 4,
              "Iac": 0,
              "Fout": 5000,
              "Vpvi": 26,
              "Ppvo": 0,
              "DCState": 1153,
              "Error": 0,
              "Err2dc": 0,
              "Err3pv": 0,
              "V_ac": 2300,
              "I_ac": 23,
              "V_dc": 4071,
              "P_rd": 0,
              "Tigbt": 55,
              "T_pcb_1": 51,
              "Power": 0,
              "V_bat": 326,
              "I_bat": -162,
              "V_12": 0,
              "V2g_id": 0,
              "Soc_set": 0,
              "Soc_bat": 582,
              "Cp_v": 0,
              "State": 0,
              "Error_1": 0,
              "Error_2": 0,
              "Channel": 0,
              "Del_Flag": 0,
              "Save_Flag": 0
            }
        """.trimIndent()

        val t = InverterParser.parseCurrentParams(capturedLiveJson)

        assertEquals("PAB500W3V2M_A834F5", t.espName)
        assertNull(t.tempBatteryC)
        assertEquals(51, t.tempPcbC)
        assertEquals(51, t.secondaryTempC)
        assertEquals("PCB", t.secondaryTempLabel)
        assertEquals(55, t.tempIgbtC)
        assertEquals(407.1, t.vDcVolts, 0.001)
        assertTrue(t.dcState.isInverter)
        assertFalse(t.hasFault)
        assertTrue(t.verificationRows.none { it.isMissing })
    }

    @Test
    fun `read_version 40 byte and 20 byte text slice into 4 fields`() {
        val text40 = "FRONT_V1.2REAR_V3.45001234567800ABCDEF12"
        val ver40 = InverterParser.parseVersion(text40)
        assertEquals(40, ver40.byteLength)
        assertTrue(ver40.isExact40Bytes)
        assertEquals("FRONT_V1.2", ver40.frontVersion)
        assertEquals("REAR_V3.45", ver40.rearVersion)
        assertEquals("0012345678", ver40.frontChecksum)
        assertEquals("00ABCDEF12", ver40.rearChecksum)

        val text20 = "1.4.2611231.4.261123"
        val ver20 = InverterParser.parseVersion(text20)
        assertEquals(20, ver20.byteLength)
        assertEquals("1.4.261123", ver20.frontVersion)
        assertEquals("1.4.261123", ver20.rearVersion)
        assertEquals("", ver20.frontChecksum)
        assertEquals("", ver20.rearChecksum)
    }

    @Test
    fun `jbd basic info and cell frame checksum and parsing`() {
        val payload = ByteArray(25)
        payload[0] = 0x05; payload[1] = 0x3C
        payload[2] = 0xFE.toByte(); payload[3] = 0x0C
        payload[4] = 0x1F; payload[5] = 0x40
        payload[6] = 0x27; payload[7] = 0x10
        payload[8] = 0x00; payload[9] = 0x0F
        payload[16] = 0x00; payload[17] = 0x01
        payload[19] = 80
        payload[21] = 4
        payload[22] = 1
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

        val resp = ByteArray(13)
        resp[0] = 0xA5.toByte()
        resp[1] = 0x01
        resp[2] = 0x90.toByte()
        resp[3] = 0x08
        resp[4] = 0x01; resp[5] = 0x00
        resp[8] = 0x75; resp[9] = 0xC6.toByte()
        resp[10] = 0x03; resp[11] = 0x98.toByte()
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
        frame[2] = 0x00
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
