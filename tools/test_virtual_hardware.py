#!/usr/bin/env python3
"""
End-to-end verification tests for virtual_maxxlion_server.py.
Spins up both virtual servers in-process on ephemeral ports (127.0.0.1:0)
and verifies all 6 endpoints and protocol invariants.
"""

from __future__ import annotations

import json
import sys
import unittest
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import Request, urlopen

TOOLS_DIR = Path(__file__).resolve().parent
if str(TOOLS_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLS_DIR))

from virtual_maxxlion_server import VirtualHardwareCluster  # noqa: E402


EXPECTED_TELEMETRY_KEYS = {
    "V_ac",
    "I_ac",
    "Fout",
    "Power",
    "Power_display",
    "V_bat",
    "I_bat",
    "Soc_bat",
    "Vpvi",
    "Ppvo",
    "Vac",
    "TempBattery",
    "Tigbt",
    "DCState",
    "Error",
    "Err2dc",
    "Err3pv",
}


def http_request(
    url: str,
    method: str = "GET",
    data: bytes | None = None,
    headers: dict[str, str] | None = None,
) -> tuple[int, dict[str, str], bytes]:
    req = Request(url, data=data, method=method, headers=headers or {})
    try:
        with urlopen(req, timeout=5) as resp:
            return resp.status, dict(resp.headers), resp.read()
    except HTTPError as err:
        return err.code, dict(err.headers), err.read()


class VirtualHardwareEndToEndTest(unittest.TestCase):
    cluster: VirtualHardwareCluster
    inv_base: str
    cloud_base: str

    @classmethod
    def setUpClass(cls) -> None:
        cls.cluster = VirtualHardwareCluster(host="127.0.0.1", inverter_port=0, cloud_port=0)
        cls.cluster.start()
        cls.inv_base = f"http://127.0.0.1:{cls.cluster.inverter_port}"
        cls.cloud_base = f"http://127.0.0.1:{cls.cluster.cloud_port}"

    @classmethod
    def tearDownClass(cls) -> None:
        cls.cluster.stop()

    def setUp(self) -> None:
        # Ensure clean baseline state before each test
        status, _, _ = http_request(f"{self.inv_base}/restore_defaults", method="POST", data=b"")
        self.assertEqual(status, 200)

    def test_01_get_current_params_schema_types_and_oscillation(self) -> None:
        samples = []
        for _ in range(5):
            status, headers, body = http_request(f"{self.inv_base}/get_current_params")
            self.assertEqual(status, 200)
            self.assertIn("application/json", headers.get("Content-Type", ""))
            payload = json.loads(body.decode("utf-8"))
            self.assertTrue(EXPECTED_TELEMETRY_KEYS.issubset(payload.keys()))
            for key in EXPECTED_TELEMETRY_KEYS:
                self.assertIsInstance(payload[key], int, f"{key} must be raw int")
                self.assertNotIsInstance(payload[key], bool)

            # Verify realistic scaled ranges per Elejoy PAB500W3V2M spec
            self.assertGreater(payload["V_ac"], 2000)   # > 200.0 V
            self.assertGreater(payload["Fout"], 4800)   # > 48.00 Hz
            self.assertGreaterEqual(payload["Power_display"], 0)
            self.assertLessEqual(payload["Power_display"], 500)
            self.assertGreater(payload["V_bat"], 1000)  # > 10.00 V
            self.assertEqual(payload["Error"], 0)
            self.assertEqual(payload["Err2dc"], 0)
            self.assertEqual(payload["Err3pv"], 0)
            samples.append(payload)

        # Confirm live oscillation across sequential polls
        distinct_powers = {s["Power"] for s in samples}
        distinct_ppvo = {s["Ppvo"] for s in samples}
        self.assertTrue(len(distinct_powers) > 1 or len(distinct_ppvo) > 1)

    def test_02_read_version_exact_40_bytes(self) -> None:
        status, headers, body = http_request(f"{self.inv_base}/read_version")
        self.assertEqual(status, 200)
        self.assertIn("text/plain", headers.get("Content-Type", ""))
        self.assertEqual(len(body), 40)
        text = body.decode("ascii")
        front = text[0:10]
        rear = text[10:20]
        checksums = text[20:40]
        self.assertEqual(len(front), 10)
        self.assertEqual(len(rear), 10)
        self.assertEqual(len(checksums), 20)
        self.assertTrue(front.strip())
        self.assertTrue(rear.strip())
        self.assertTrue(checksums.strip())

    def test_03_soc_set_validation_and_state_update(self) -> None:
        # Valid raw ASCII body matching InverterApiClient.setLowSocThreshold
        status, _, body = http_request(
            f"{self.inv_base}/soc_set",
            method="POST",
            data=b"35",
            headers={"Content-Type": "application/x-www-form-urlencoded"},
        )
        self.assertEqual(status, 200)
        self.assertIn("35", body.decode("utf-8"))

        # Confirm virtual state updated (also verify floor behavior when Low-SOC = 95%)
        status, _, _ = http_request(
            f"{self.inv_base}/soc_set",
            method="POST",
            data=b"95",
            headers={"Content-Type": "application/x-www-form-urlencoded"},
        )
        self.assertEqual(status, 200)
        _, _, params_body = http_request(f"{self.inv_base}/get_current_params")
        params = json.loads(params_body.decode("utf-8"))
        self.assertEqual(params["SimLowSoc"], 95)
        self.assertGreaterEqual(params["Soc_bat"], 950)

        # Out-of-range and malformed inputs must return 400
        for bad in (b"-1", b"101", b"abc", b""):
            bad_status, _, _ = http_request(
                f"{self.inv_base}/soc_set",
                method="POST",
                data=bad,
                headers={"Content-Type": "application/x-www-form-urlencoded"},
            )
            self.assertEqual(bad_status, 400, f"Expected 400 for payload {bad!r}")

    def test_04_fault_injection_html_panel_and_restore_defaults(self) -> None:
        # Virtual 2.4" LCD Control Panel HTML page
        status, headers, html_body = http_request(f"{self.inv_base}/")
        self.assertEqual(status, 200)
        self.assertIn("text/html", headers.get("Content-Type", ""))
        html_text = html_body.decode("utf-8")
        self.assertIn("Elejoy PAB500W3V2M", html_text)
        self.assertIn('Virtual 2.4" LCD Panel', html_text)
        self.assertIn("/get_current_params", html_text)
        self.assertIn("/read_version", html_text)
        self.assertIn("toggleDcBit", html_text)
        self.assertIn("BUZZER", html_text)

        # Toggle DCState UPS bit (bit 14) ON via GET /sim/dcstate?bit=14&on=1
        status, _, dc_body = http_request(f"{self.inv_base}/sim/dcstate?bit=14&on=1")
        self.assertEqual(status, 200)
        dc_res = json.loads(dc_body.decode("utf-8"))
        self.assertTrue((dc_res["DCState"] & (1 << 14)) != 0)

        # Inject fault via GET /sim/fault?on=1
        status, _, fault_body = http_request(f"{self.inv_base}/sim/fault?on=1")
        self.assertEqual(status, 200)
        fault_res = json.loads(fault_body.decode("utf-8"))
        self.assertTrue(fault_res["fault_injected"])

        _, _, params_body = http_request(f"{self.inv_base}/get_current_params")
        params = json.loads(params_body.decode("utf-8"))
        self.assertNotEqual(params["Error"], 0)
        self.assertNotEqual(params["Err2dc"], 0)
        self.assertTrue((params["DCState"] & (1 << 14)) != 0)

        # Clear fault via GET /sim/fault?on=0
        status, _, clear_body = http_request(f"{self.inv_base}/sim/fault?on=0")
        self.assertEqual(status, 200)
        clear_res = json.loads(clear_body.decode("utf-8"))
        self.assertFalse(clear_res["fault_injected"])

        # Set Low-SOC=45 + inject fault, then verify POST /restore_defaults resets all
        http_request(f"{self.inv_base}/soc_set", method="POST", data=b"45")
        http_request(f"{self.inv_base}/sim/fault?on=1")
        status, _, _ = http_request(f"{self.inv_base}/restore_defaults", method="POST", data=b"")
        self.assertEqual(status, 200)

        _, _, params_after = http_request(f"{self.inv_base}/get_current_params")
        after = json.loads(params_after.decode("utf-8"))
        self.assertEqual(after["SimLowSoc"], 20)
        self.assertEqual(after["Error"], 0)
        self.assertEqual(after["Err2dc"], 0)
        self.assertEqual(after["Err3pv"], 0)
        self.assertEqual(after["DCState"], 8201)

    def test_05_cloud_sync_endpoint_validation_ring_buffer_and_logs_page(self) -> None:
        # Invalid JSON / missing fields must fail with 400
        bad_status, _, _ = http_request(
            f"{self.cloud_base}/api/v1/telemetry/sync",
            method="POST",
            data=b"{bad json",
            headers={"Content-Type": "application/json"},
        )
        self.assertEqual(bad_status, 400)

        missing_status, _, _ = http_request(
            f"{self.cloud_base}/api/v1/telemetry/sync",
            method="POST",
            data=json.dumps({"device_serial": "MXL-001"}).encode("utf-8"),
            headers={"Content-Type": "application/json"},
        )
        self.assertEqual(missing_status, 400)

        # Push 55 valid records to verify 50-record ring buffer cap
        for idx in range(1, 56):
            envelope = {
                "device_serial": f"PAB500W3V2M-{idx:03d}",
                "model_type": "Inverter",
                "gps_city": "Bengaluru",
                "timestamp": f"2026-12-14T18:00:{idx % 60:02d}Z",
                "raw_payload": {"Power": 300 + idx, "Soc_bat": 840},
            }
            status, headers, body = http_request(
                f"{self.cloud_base}/api/v1/telemetry/sync",
                method="POST",
                data=json.dumps(envelope).encode("utf-8"),
                headers={"Content-Type": "application/json; charset=utf-8"},
            )
            self.assertEqual(status, 200)
            self.assertIn("application/json", headers.get("Content-Type", ""))
            resp_json = json.loads(body.decode("utf-8"))
            self.assertEqual(resp_json["status"], "ok")
            self.assertTrue(resp_json["accepted"])
            self.assertLessEqual(resp_json["stored_count"], 50)

        # Verify GET / on 8081 renders HTML showing latest records and retaining only last 50
        status, headers, html_body = http_request(f"{self.cloud_base}/")
        self.assertEqual(status, 200)
        self.assertIn("text/html", headers.get("Content-Type", ""))
        page_text = html_body.decode("utf-8")
        self.assertIn("PAB500W3V2M-055", page_text)
        self.assertIn("PAB500W3V2M-006", page_text)
        self.assertNotIn("PAB500W3V2M-005", page_text)


if __name__ == "__main__":
    unittest.main(verbosity=2)
