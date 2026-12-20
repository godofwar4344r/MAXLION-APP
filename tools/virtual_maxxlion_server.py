#!/usr/bin/env python3
"""
Zero-dependency Virtual Hardware & Indian Cloud Sync Server for MAXXLION Smart Power.

Simulates:
1. Elejoy PAB500W3V2M Hybrid Inverter SoftAP HTTP API (default 0.0.0.0:8080)
   - GET  /get_current_params
   - GET  /read_version
   - POST /soc_set
   - POST /restore_defaults
   - GET  /
   - GET  /sim/fault?on=1|0
2. Indian Cloud Telemetry Sync Mock API (default 0.0.0.0:8081)
   - POST /api/v1/telemetry/sync
   - GET  /
"""

from __future__ import annotations

import argparse
from collections import deque
from dataclasses import dataclass, field
from datetime import datetime, timezone
import html
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import math
import socket
import threading
import time
from typing import Any
from urllib.parse import parse_qs, urlparse


VERSION_FRONT = b"MXL-F2.40 "   # 10 bytes [0..10]
VERSION_REAR = b"PAB500-R12"    # 10 bytes [10..20]
VERSION_CSUM = b"A7F912C409B8E11D3A02"  # 20 bytes [20..40]
VERSION_PAYLOAD = VERSION_FRONT + VERSION_REAR + VERSION_CSUM
assert len(VERSION_PAYLOAD) == 40


DEFAULT_DC_STATE = (1 << 0) | (1 << 3) | (1 << 13)  # Inverter + PV Chg + AUTO = 8201
ALLOWED_DC_STATE_BITS = (0, 1, 2, 3, 13, 14)


@dataclass
class VirtualInverterState:
    """Thread-safe mutable state for the simulated Elejoy PAB500W3V2M inverter."""

    low_soc_percent: int = 20
    fault_injected: bool = False
    error_code: int = 0
    err2dc_code: int = 0
    err3pv_code: int = 0
    dc_state_bits: int = DEFAULT_DC_STATE
    channel_hex: str = "0"
    tick: int = 0
    sync_clock: bool = False
    recent_clients: deque[dict[str, str]] = field(default_factory=lambda: deque(maxlen=12), repr=False)
    _lock: threading.Lock = field(default_factory=threading.Lock, repr=False)

    def record_client(self, ip: str, method: str, path: str, status: int) -> None:
        ts = datetime.now().strftime("%H:%M:%S")
        with self._lock:
            self.recent_clients.appendleft({
                "time": ts,
                "ip": ip,
                "method": method,
                "path": path,
                "status": str(status),
            })

    def get_recent_clients(self) -> list[dict[str, str]]:
        with self._lock:
            return list(self.recent_clients)

    def set_fault(self, enabled: bool) -> dict[str, int | bool]:
        with self._lock:
            self.fault_injected = enabled
            if enabled:
                self.error_code = 12
                self.err2dc_code = 4
                self.err3pv_code = 0
            else:
                self.error_code = 0
                self.err2dc_code = 0
                self.err3pv_code = 0
            return {
                "fault_injected": self.fault_injected,
                "Error": self.error_code,
                "Err2dc": self.err2dc_code,
                "Err3pv": self.err3pv_code,
            }

    def set_dc_state_bit(self, bit: int, enabled: bool) -> dict[str, int]:
        if bit not in ALLOWED_DC_STATE_BITS:
            raise ValueError(f"Unsupported DCState bit {bit}; allowed: {ALLOWED_DC_STATE_BITS}")
        with self._lock:
            if enabled:
                self.dc_state_bits |= 1 << bit
            else:
                self.dc_state_bits &= ~(1 << bit)
            return {"DCState": self.dc_state_bits}

    def set_low_soc(self, soc: int) -> int:
        if not (0 <= soc <= 100):
            raise ValueError(f"Low-SOC must be between 0 and 100, got {soc}")
        with self._lock:
            self.low_soc_percent = soc
            return self.low_soc_percent

    def restore_defaults(self) -> dict[str, int | bool]:
        with self._lock:
            self.low_soc_percent = 20
            self.fault_injected = False
            self.error_code = 0
            self.err2dc_code = 0
            self.err3pv_code = 0
            self.dc_state_bits = DEFAULT_DC_STATE
            return {
                "low_soc_percent": self.low_soc_percent,
                "fault_injected": self.fault_injected,
                "DCState": self.dc_state_bits,
            }

    def snapshot_status(self) -> dict[str, Any]:
        with self._lock:
            return {
                "low_soc_percent": self.low_soc_percent,
                "fault_injected": self.fault_injected,
                "error_code": self.error_code,
                "err2dc_code": self.err2dc_code,
                "err3pv_code": self.err3pv_code,
                "dc_state_bits": self.dc_state_bits,
                "tick": self.tick,
            }

    def next_params(self) -> dict[str, int]:
        """Generate realistic oscillating raw integer parameters matching hardware scaling."""
        with self._lock:
            if self.sync_clock:
                # Lock all clients (PC browser + mobile app) to identical readings per 2-second window
                bucket = int(time.time() // 2)
                t = float(bucket * 2)
                step = bucket
            else:
                self.tick += 1
                t = time.monotonic()
                step = self.tick
            wave = math.sin(t * 0.9 + step * 0.2)
            wave_fast = math.cos(t * 1.7 + step * 0.35)

            # AC Output: 230.0 V +/- 0.8 V (V_ac / 10)
            v_ac = int(round(2304 + 6 * wave_fast))
            # Load Power: ~320 W +/- 35 W (direct W)
            power = int(round(320 + 35 * wave))
            power = max(40, min(500, power))
            # AC Current: I_ac / 100 = Power / (V_ac / 10)
            v_ac_volts = v_ac / 10.0
            i_ac = int(round((power / v_ac_volts) * 100.0))
            # Output Frequency: ~50.00 Hz +/- 0.03 Hz (Fout / 100)
            f_out = int(round(5000 + 3 * wave_fast))
            # Load % = Power_display / 5 (500 W nominal -> 0..500 raw)
            power_display = max(0, min(500, int(round((power / 500.0) * 500.0))))

            # Solar PV: ~415 W +/- 45 W (direct W), ~38.4 V +/- 0.5 V (Vpvi / 10)
            ppvo = int(round(415 + 45 * math.sin(t * 0.6 + step * 0.15)))
            ppvo = max(0, ppvo)
            vpvi = int(round(384 + 5 * wave)) if ppvo > 0 else 0

            # Battery: ~13.28 V +/- 0.08 V (V_bat / 100)
            v_bat = int(round(1328 + 8 * wave))
            # Battery current (I_bat / 100, signed): charging when PV > Load, discharging otherwise
            net_watts = ppvo - power
            v_bat_volts = v_bat / 100.0
            i_bat = int(round((net_watts / v_bat_volts) * 100.0))
            # Battery SOC (Soc_bat / 10): ~84.0% oscillating, respecting virtual low-SOC floor
            base_soc = int(round(840 + 12 * math.sin(t * 0.25 + step * 0.05)))
            soc_bat = max(self.low_soc_percent * 10, min(1000, base_soc))

            # Grid AC Input: ~228.5 V +/- 1.2 V (Vac / 10)
            vac_grid = int(round(2285 + 12 * wave_fast))

            # Temperatures (signed int °C)
            temp_battery = int(round(31 + 1 * wave))
            temp_igbt = int(round(42 + 2 * wave_fast))

            dc_state = self.dc_state_bits

            return {
                "ESP_version": "PAB500W3V2M_0x978F",
                "ESP_name": "PAB500W3V2M_VIRTUAL",
                "inverter_valid": True,
                "dc_valid": True,
                "pv_valid": True,
                "V_ac": v_ac,
                "I_ac": i_ac,
                "V_dc": 4071,
                "Fout": f_out,
                "Power": power,
                "Power_display": power_display,
                "V_bat": v_bat,
                "I_bat": i_bat,
                "Soc_bat": soc_bat,
                "Vpvi": vpvi,
                "Ppvo": ppvo,
                "Vac": vac_grid,
                "Iac": 0,
                "PllAmplitude": f_out,
                "T_pcb_1": temp_battery + 18,
                "TempBattery": temp_battery,
                "Tigbt": temp_igbt,
                "RuntimeSeconds": int(time.monotonic()),
                "DCState": dc_state,
                "Error": self.error_code,
                "Err2dc": self.err2dc_code,
                "Err3pv": self.err3pv_code,
                "Channel": self.channel_hex,
                "SimLowSoc": self.low_soc_percent,
            }


@dataclass
class CloudSyncStore:
    """Thread-safe ring buffer storing the last 50 received cloud sync payloads."""

    max_records: int = 50
    _records: deque[dict[str, Any]] = field(init=False, repr=False)
    _lock: threading.Lock = field(default_factory=threading.Lock, repr=False)
    total_received: int = 0

    def __post_init__(self) -> None:
        self._records = deque(maxlen=self.max_records)

    def add_record(self, payload: dict[str, Any], remote_addr: str) -> dict[str, Any]:
        required_str_fields = ("device_serial", "model_type", "timestamp")
        for key in required_str_fields:
            val = payload.get(key)
            if not isinstance(val, str) or not val.strip():
                raise ValueError(f"Missing or invalid non-empty string field '{key}'")

        if "raw_payload" not in payload or payload["raw_payload"] is None:
            raise ValueError("Missing required field 'raw_payload'")

        received_at = datetime.now(timezone.utc).isoformat()
        with self._lock:
            self.total_received += 1
            entry = {
                "seq": self.total_received,
                "received_at": received_at,
                "remote_addr": remote_addr,
                "device_serial": payload["device_serial"],
                "model_type": payload["model_type"],
                "gps_city": payload.get("gps_city"),
                "timestamp": payload["timestamp"],
                "raw_payload": payload["raw_payload"],
            }
            self._records.append(entry)
            stored_count = len(self._records)

        return {
            "status": "ok",
            "accepted": True,
            "seq": entry["seq"],
            "stored_count": stored_count,
            "device_serial": entry["device_serial"],
            "received_at": received_at,
        }

    def list_records(self) -> tuple[int, list[dict[str, Any]]]:
        with self._lock:
            return self.total_received, list(reversed(self._records))


def _parse_soc_body(raw_bytes: bytes) -> int:
    text = raw_bytes.decode("utf-8", errors="replace").strip()
    if not text:
        raise ValueError("Empty request body; expected integer 0..100")

    # Primary Android client format: raw ASCII digits e.g. "20"
    try:
        return int(text)
    except ValueError:
        pass

    # Fallback if submitted via HTML form encoding e.g. "soc=20"
    parsed = parse_qs(text, keep_blank_values=False)
    for key in ("soc", "value", "low_soc"):
        if key in parsed and parsed[key]:
            return int(parsed[key][0].strip())

    raise ValueError(f"Invalid Low-SOC value: {text!r}")


_VIRTUAL_LCD_HTML = r"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Elejoy PAB500W3V2M Virtual 2.4" LCD Panel</title>
<style>
  :root {
    --bg: #070b10;
    --bezel: #111827;
    --lcd: #0b1622;
    --lcd-border: #1e3a5f;
    --text: #e5eef8;
    --muted: #8aa0b8;
    --solar: #f59e0b;
    --bat: #10b981;
    --ac: #0ea5e9;
    --grid: #a855f7;
    --danger: #ef4444;
  }
  * { box-sizing: border-box; }
  body {
    margin: 0;
    padding: 20px;
    background: radial-gradient(circle at top, #0f172a 0%, var(--bg) 70%);
    color: var(--text);
    font-family: ui-sans-serif, system-ui, -apple-system, Segoe UI, Roboto, sans-serif;
  }
  .chassis {
    max-width: 960px;
    margin: 0 auto;
    background: var(--bezel);
    border: 2px solid #263244;
    border-radius: 22px;
    padding: 20px;
    box-shadow: 0 24px 60px rgba(0, 0, 0, 0.65);
  }
  .topbar {
    display: flex;
    flex-wrap: wrap;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
    margin-bottom: 14px;
  }
  .brand { font-size: 18px; font-weight: 800; letter-spacing: 0.4px; }
  .brand small { color: var(--muted); font-weight: 500; font-size: 13px; margin-left: 8px; }
  .status-row { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; }
  .pill {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 5px 12px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 700;
    border: 1px solid #2a394e;
    background: #0d1420;
  }
  .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--bat); box-shadow: 0 0 8px var(--bat); }
  .pill.fault { background: rgba(239,68,68,0.16); border-color: var(--danger); color: #fca5a5; animation: pulse 1s infinite; }
  .pill.fault .dot { background: var(--danger); box-shadow: 0 0 10px var(--danger); }
  @keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.55; } }

  /* 2.4" Virtual LCD Bezel */
  .lcd-screen {
    background: linear-gradient(180deg, #08121d 0%, var(--lcd) 100%);
    border: 3px solid var(--lcd-border);
    border-radius: 14px;
    padding: 16px;
    box-shadow: inset 0 0 28px rgba(14, 165, 233, 0.14);
  }
  .lcd-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
    gap: 12px;
  }
  .lcd-tile {
    background: rgba(15, 28, 46, 0.78);
    border: 1px solid rgba(56, 189, 248, 0.18);
    border-radius: 10px;
    padding: 12px 14px;
  }
  .lcd-label { font-size: 11px; text-transform: uppercase; letter-spacing: 0.8px; color: var(--muted); font-weight: 700; }
  .lcd-val { font-family: ui-monospace, SFMono-Regular, Consolas, monospace; font-size: 26px; font-weight: 800; margin: 4px 0; }
  .lcd-sub { font-family: ui-monospace, SFMono-Regular, Consolas, monospace; font-size: 12px; color: #b7c9dc; }
  .c-solar { color: var(--solar); }
  .c-bat { color: var(--bat); }
  .c-ac { color: var(--ac); }
  .c-grid { color: var(--grid); }
  .c-warn { color: #f87171; }
  .bar-wrap { height: 7px; background: #162436; border-radius: 999px; overflow: hidden; margin-top: 8px; }
  .bar-fill { height: 100%; border-radius: 999px; transition: width 0.35s ease; }

  .controls {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
    gap: 14px;
    margin-top: 16px;
  }
  .panel {
    background: #0d1420;
    border: 1px solid #1f2b3d;
    border-radius: 12px;
    padding: 14px;
  }
  .panel h3 { margin: 0 0 10px 0; font-size: 13px; text-transform: uppercase; letter-spacing: 0.6px; color: #cbd5e1; }
  .chip-row { display: flex; flex-wrap: wrap; gap: 8px; }
  .chip {
    padding: 7px 12px;
    border-radius: 8px;
    border: 1px solid #2b3b52;
    background: #131e2e;
    color: #94a3b8;
    font-size: 12px;
    font-weight: 700;
    cursor: pointer;
  }
  .chip.active { background: rgba(14,165,233,0.18); border-color: var(--ac); color: #7dd3fc; }
  .btn {
    padding: 8px 13px;
    border-radius: 8px;
    border: 0;
    font-weight: 700;
    font-size: 12px;
    cursor: pointer;
    color: #fff;
    text-decoration: none;
    display: inline-block;
  }
  .btn-danger { background: #dc2626; }
  .btn-ok { background: #059669; }
  .btn-info { background: #0284c7; }
  .btn-muted { background: #334155; }
  .fw-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
    gap: 8px;
    font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
    font-size: 12px;
  }
  .fw-box { background: #131e2e; border: 1px solid #243347; border-radius: 8px; padding: 8px 10px; }
  .footer-bar {
    margin-top: 12px;
    display: flex;
    flex-wrap: wrap;
    justify-content: space-between;
    align-items: center;
    gap: 8px;
    font-size: 12px;
    color: var(--muted);
  }
  code { background: #162233; padding: 2px 6px; border-radius: 4px; color: #93c5fd; }
</style>
</head>
<body>
<div class="chassis">
  <div class="topbar">
    <div class="brand">MAXXLION Virtual 2.4" LCD Panel <small>Elejoy PAB500W3V2M</small></div>
    <div class="status-row">
      <span id="live-pill" class="pill"><span class="dot"></span><span id="live-text">LIVE 1Hz</span></span>
      <span id="buzzer-pill" class="pill"><span class="dot"></span><span id="buzzer-text">BUZZER: SILENT (NO FAULT)</span></span>
    </div>
  </div>

  <div class="lcd-screen">
    <div class="lcd-grid">
      <div class="lcd-tile">
        <div class="lcd-label">Solar PV Input</div>
        <div id="pv-power" class="lcd-val c-solar">-- W</div>
        <div id="pv-sub" class="lcd-sub">Vpvi: -- V</div>
      </div>
      <div class="lcd-tile">
        <div class="lcd-label">Battery Bank (LiFePO4)</div>
        <div id="bat-soc" class="lcd-val c-bat">-- %</div>
        <div id="bat-sub" class="lcd-sub">-- V | -- A</div>
        <div class="bar-wrap"><div id="soc-bar" class="bar-fill" style="width:0%;background:var(--bat);"></div></div>
      </div>
      <div class="lcd-tile">
        <div class="lcd-label">AC Inverter Output</div>
        <div id="ac-power" class="lcd-val c-ac">-- W</div>
        <div id="ac-sub" class="lcd-sub">-- V | -- A | -- Hz</div>
        <div class="bar-wrap"><div id="load-bar" class="bar-fill" style="width:0%;background:var(--ac);"></div></div>
      </div>
      <div class="lcd-tile">
        <div class="lcd-label">Grid &amp; Thermal</div>
        <div id="grid-vac" class="lcd-val c-grid">-- V</div>
        <div id="temp-sub" class="lcd-sub">Bat: -- °C | IGBT: -- °C</div>
      </div>
    </div>
  </div>

  <div class="controls">
    <div class="panel">
      <h3>DCState Operating Mode Toggles (<span id="dcstate-hex">0x2009</span>)</h3>
      <div class="chip-row" id="dcstate-chips">
        <button class="chip" data-bit="0" onclick="toggleDcBit(0)">Inverter (B0)</button>
        <button class="chip" data-bit="1" onclick="toggleDcBit(1)">Bypass (B1)</button>
        <button class="chip" data-bit="2" onclick="toggleDcBit(2)">Grid Chg (B2)</button>
        <button class="chip" data-bit="3" onclick="toggleDcBit(3)">PV Chg (B3)</button>
        <button class="chip" data-bit="13" onclick="toggleDcBit(13)">AUTO (B13)</button>
        <button class="chip" data-bit="14" onclick="toggleDcBit(14)">UPS (B14)</button>
      </div>
      <div style="margin-top:12px;">
        <h3>Fault &amp; Buzzer Simulator</h3>
        <div class="chip-row">
          <button class="btn btn-danger" onclick="setFault(1)">Inject Fault (/sim/fault?on=1)</button>
          <button class="btn btn-ok" onclick="setFault(0)">Clear Fault (/sim/fault?on=0)</button>
        </div>
        <div id="fault-regs" class="lcd-sub" style="margin-top:8px;">Error=0 | Err2dc=0 | Err3pv=0</div>
      </div>
    </div>

    <div class="panel">
      <h3>Low-SOC Cutoff &amp; Factory Reset</h3>
      <div class="lcd-sub">Active Low-SOC Threshold: <strong id="lowsoc-val" style="color:#fff;">20%</strong></div>
      <div style="display:flex;align-items:center;gap:10px;margin:10px 0;">
        <input id="lowsoc-slider" type="range" min="0" max="100" value="20" style="flex:1;" oninput="document.getElementById('lowsoc-draft').textContent=this.value+'%'">
        <span id="lowsoc-draft" style="min-width:38px;font-weight:700;">20%</span>
        <button class="btn btn-info" onclick="applyLowSoc(document.getElementById('lowsoc-slider').value)">Apply</button>
      </div>
      <div class="chip-row">
        <button class="btn btn-muted" onclick="applyLowSoc(15)">15%</button>
        <button class="btn btn-muted" onclick="applyLowSoc(20)">20%</button>
        <button class="btn btn-muted" onclick="applyLowSoc(30)">30%</button>
        <button class="btn btn-muted" onclick="applyLowSoc(90)">90% (Test Clamp)</button>
        <button class="btn btn-ok" onclick="restoreDefaults()">Restore Defaults</button>
      </div>
      <div id="action-msg" class="lcd-sub" style="margin-top:8px;color:#7dd3fc;"></div>
    </div>
  </div>

  <div class="panel" style="margin-top:14px;">
    <h3>40-Byte Firmware Version (<code>GET /read_version</code>)</h3>
    <div class="fw-grid">
      <div class="fw-box">Front [0..10]: <strong id="fw-front">--</strong></div>
      <div class="fw-box">Rear [10..20]: <strong id="fw-rear">--</strong></div>
      <div class="fw-box">Checksums [20..40]: <strong id="fw-csum">--</strong></div>
      <div class="fw-box">Length: <strong id="fw-len">40 bytes</strong></div>
    </div>
  </div>

  <div class="footer-bar">
    <span>Raw Endpoints: <a href="/get_current_params" style="color:#38bdf8;">/get_current_params</a> &middot; <a href="/read_version" style="color:#38bdf8;">/read_version</a> &middot; <span id="client-badge" style="color:#10b981;">Checking phone polls...</span></span>
    <span id="raw-preview">Raw: waiting...</span>
  </div>
</div>

<script>
const INITIAL_PARAMS = __INITIAL_PARAMS_JSON__;
const INITIAL_VERSION = "__INITIAL_VERSION__";
let currentDcState = INITIAL_PARAMS.DCState || 0;

function renderVersion(text) {
  document.getElementById("fw-front").textContent = text.slice(0, 10).trim();
  document.getElementById("fw-rear").textContent = text.slice(10, 20).trim();
  document.getElementById("fw-csum").textContent = text.slice(20, 40).trim();
  document.getElementById("fw-len").textContent = text.length + " bytes";
}

function renderParams(p) {
  currentDcState = p.DCState >>> 0;
  document.getElementById("pv-power").textContent = p.Ppvo + " W";
  document.getElementById("pv-sub").textContent = "Vpvi: " + (p.Vpvi / 10).toFixed(1) + " V";

  const soc = (p.Soc_bat / 10);
  const iBat = (p.I_bat / 100);
  const batState = iBat > 0.1 ? "Charging" : (iBat < -0.1 ? "Discharging" : "Standby");
  document.getElementById("bat-soc").textContent = soc.toFixed(1) + " %";
  document.getElementById("bat-sub").textContent =
    (p.V_bat / 100).toFixed(2) + " V | " + (iBat >= 0 ? "+" : "") + iBat.toFixed(2) + " A (" + batState + ")";
  document.getElementById("soc-bar").style.width = Math.max(0, Math.min(100, soc)) + "%";

  const loadPct = p.Power_display / 5;
  document.getElementById("ac-power").textContent = p.Power + " W";
  document.getElementById("ac-sub").textContent =
    (p.V_ac / 10).toFixed(1) + " V | " + (p.I_ac / 100).toFixed(2) + " A | " + (p.Fout / 100).toFixed(2) + " Hz (" + loadPct.toFixed(0) + "%)";
  document.getElementById("load-bar").style.width = Math.max(0, Math.min(100, loadPct)) + "%";

  document.getElementById("grid-vac").textContent = (p.Vac / 10).toFixed(1) + " V";
  document.getElementById("temp-sub").textContent = "Bat: " + p.TempBattery + " °C | IGBT: " + p.Tigbt + " °C";

  document.getElementById("dcstate-hex").textContent = "0x" + currentDcState.toString(16).toUpperCase().padStart(4, "0");
  document.querySelectorAll("#dcstate-chips .chip").forEach((btn) => {
    const bit = parseInt(btn.dataset.bit, 10);
    btn.classList.toggle("active", (currentDcState & (1 << bit)) !== 0);
  });

  const hasFault = (p.Error !== 0) || (p.Err2dc !== 0) || (p.Err3pv !== 0);
  const buzPill = document.getElementById("buzzer-pill");
  const buzText = document.getElementById("buzzer-text");
  buzPill.classList.toggle("fault", hasFault);
  buzText.textContent = hasFault
    ? ("BUZZER BEEPING: FAULT (Error=" + p.Error + ", Err2dc=" + p.Err2dc + ")")
    : "BUZZER: SILENT (NO FAULT)";
  document.getElementById("fault-regs").textContent =
    "Error=" + p.Error + " | Err2dc=" + p.Err2dc + " | Err3pv=" + p.Err3pv;

  if (typeof p.SimLowSoc === "number") {
    document.getElementById("lowsoc-val").textContent = p.SimLowSoc + "%";
  }
  document.getElementById("raw-preview").textContent =
    "V_ac=" + p.V_ac + " Power=" + p.Power + " V_bat=" + p.V_bat + " Soc_bat=" + p.Soc_bat + " DCState=" + p.DCState;
}

async function pollParams() {
  try {
    const r = await fetch("/get_current_params", { cache: "no-store" });
    if (r.ok) {
      const data = await r.json();
      renderParams(data);
      document.getElementById("live-text").textContent = "LIVE 1Hz";
    }
    const c = await fetch("/sim/clients", { cache: "no-store" });
    if (c.ok) {
      const clients = await c.json();
      const mobile = clients.find(x => x.ip !== "127.0.0.1" && x.ip !== "::1");
      document.getElementById("client-badge").textContent = mobile
        ? ("Phone Connected: " + mobile.ip + " (" + mobile.method + " " + mobile.path + " @ " + mobile.time + ")")
        : "Waiting for mobile app poll...";
    }
  } catch (e) {
    document.getElementById("live-text").textContent = "LINK LOST";
  }
}

async function toggleDcBit(bit) {
  const isOn = (currentDcState & (1 << bit)) !== 0;
  const next = isOn ? 0 : 1;
  await fetch("/sim/dcstate?bit=" + bit + "&on=" + next);
  await pollParams();
}

async function setFault(on) {
  await fetch("/sim/fault?on=" + on);
  document.getElementById("action-msg").textContent = on ? "Fault injected (buzzer active)" : "Fault cleared";
  await pollParams();
}

async function applyLowSoc(val) {
  const r = await fetch("/soc_set", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: String(val)
  });
  const txt = await r.text();
  document.getElementById("lowsoc-slider").value = val;
  document.getElementById("lowsoc-draft").textContent = val + "%";
  document.getElementById("action-msg").textContent = txt;
  await pollParams();
}

async function restoreDefaults() {
  const r = await fetch("/restore_defaults", { method: "POST", body: "" });
  const txt = await r.text();
  document.getElementById("lowsoc-slider").value = 20;
  document.getElementById("lowsoc-draft").textContent = "20%";
  document.getElementById("action-msg").textContent = txt;
  await pollParams();
}

renderVersion(INITIAL_VERSION);
renderParams(INITIAL_PARAMS);
fetch("/read_version", { cache: "no-store" }).then(r => r.text()).then(renderVersion).catch(() => {});
setInterval(pollParams, 1000);
</script>
</body>
</html>
"""


def _make_inverter_handler(state: VirtualInverterState) -> type[BaseHTTPRequestHandler]:
    class InverterRequestHandler(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def log_message(self, format: str, *args: Any) -> None:  # noqa: A002
            # Keep stdout clean during automated tests; interactive runs still show banner.
            pass

        def _send_bytes(self, status: int, content_type: str, data: bytes) -> None:
            self.send_response(status)
            self.send_header("Content-Type", content_type)
            self.send_header("Content-Length", str(len(data)))
            self.send_header("Cache-Control", "no-store")
            self.send_header("Connection", "close")
            self.end_headers()
            self.wfile.write(data)

        def _send_json(self, status: int, obj: Any) -> None:
            body = json.dumps(obj, separators=(",", ":")).encode("utf-8")
            self._send_bytes(status, "application/json; charset=utf-8", body)

        def _send_text(self, status: int, text: str) -> None:
            self._send_bytes(status, "text/plain; charset=utf-8", text.encode("utf-8"))

        def _send_html(self, status: int, body_html: str) -> None:
            self._send_bytes(status, "text/html; charset=utf-8", body_html.encode("utf-8"))

        def _read_body(self) -> bytes:
            length_hdr = self.headers.get("Content-Length")
            if not length_hdr:
                return b""
            length = max(0, int(length_hdr))
            return self.rfile.read(length) if length > 0 else b""

        def do_GET(self) -> None:  # noqa: N802
            parsed = urlparse(self.path)
            path = parsed.path

            if path == "/get_current_params":
                state.record_client(self.client_address[0], "GET", path, 200)
                self._send_json(HTTPStatus.OK, state.next_params())
                return

            if path == "/sim/clients":
                self._send_json(HTTPStatus.OK, state.get_recent_clients())
                return

            if path == "/read_version":
                state.record_client(self.client_address[0], "GET", path, 200)
                self._send_bytes(HTTPStatus.OK, "text/plain; charset=ascii", VERSION_PAYLOAD)
                return

            if path == "/sim/fault":
                qs = parse_qs(parsed.query)
                on_vals = qs.get("on", [])
                if not on_vals:
                    self._send_text(HTTPStatus.BAD_REQUEST, "Missing query parameter 'on=1' or 'on=0'")
                    return
                val = on_vals[0].strip().lower()
                if val in ("1", "true", "yes", "on"):
                    res = state.set_fault(True)
                elif val in ("0", "false", "no", "off"):
                    res = state.set_fault(False)
                else:
                    self._send_text(HTTPStatus.BAD_REQUEST, f"Invalid 'on' parameter: {val!r}")
                    return

                accept = self.headers.get("Accept", "")
                if "text/html" in accept:
                    label = "FAULT INJECTED" if res["fault_injected"] else "NORMAL (NO FAULT)"
                    page = f"""<!doctype html>
<html><head><meta charset="utf-8"><meta http-equiv="refresh" content="1;url=/">
<title>MAXXLION Fault Toggle</title></head>
<body style="font-family:sans-serif;background:#0b1117;color:#e5e7eb;padding:24px;">
<h2>Virtual Inverter Fault State: {html.escape(label)}</h2>
<p>Error={res['Error']}, Err2dc={res['Err2dc']}, Err3pv={res['Err3pv']}</p>
<p><a href="/" style="color:#38bdf8;">Back to Inverter Control Panel</a></p>
</body></html>"""
                    self._send_html(HTTPStatus.OK, page)
                else:
                    self._send_json(HTTPStatus.OK, res)
                return

            if path == "/sim/dcstate":
                qs = parse_qs(parsed.query)
                bit_vals = qs.get("bit", [])
                on_vals = qs.get("on", [])
                if not bit_vals or not on_vals:
                    self._send_text(HTTPStatus.BAD_REQUEST, "Missing 'bit' and 'on' query parameters")
                    return
                try:
                    bit = int(bit_vals[0].strip())
                    val = on_vals[0].strip().lower()
                    if val in ("1", "true", "yes", "on"):
                        enabled = True
                    elif val in ("0", "false", "no", "off"):
                        enabled = False
                    else:
                        raise ValueError(f"Invalid 'on' parameter: {val!r}")
                    res = state.set_dc_state_bit(bit, enabled)
                except ValueError as exc:
                    self._send_text(HTTPStatus.BAD_REQUEST, str(exc))
                    return
                self._send_json(HTTPStatus.OK, res)
                return

            if path == "/":
                params = state.next_params()
                version_str = VERSION_PAYLOAD.decode("ascii")
                page = _VIRTUAL_LCD_HTML.replace(
                    "__INITIAL_PARAMS_JSON__", json.dumps(params, separators=(",", ":"))
                ).replace(
                    "__INITIAL_VERSION__", html.escape(version_str)
                )
                self._send_html(HTTPStatus.OK, page)
                return

            self._send_text(HTTPStatus.NOT_FOUND, f"Not found: {path}")

        def do_POST(self) -> None:  # noqa: N802
            parsed = urlparse(self.path)
            path = parsed.path
            raw_body = self._read_body()

            if path == "/soc_set":
                try:
                    soc_val = _parse_soc_body(raw_body)
                    updated = state.set_low_soc(soc_val)
                except ValueError as exc:
                    state.record_client(self.client_address[0], "POST", path, 400)
                    self._send_text(HTTPStatus.BAD_REQUEST, str(exc))
                    return
                state.record_client(self.client_address[0], "POST", f"{path} ({updated}%)", 200)
                self._send_text(HTTPStatus.OK, f"OK: Low-SOC={updated}%")
                return

            if path == "/channel_set":
                ch_text = raw_body.decode("utf-8", errors="replace").strip().upper()
                if len(ch_text) != 1 or ch_text not in "0123456789ABCDEF":
                    state.record_client(self.client_address[0], "POST", path, 400)
                    self._send_text(HTTPStatus.BAD_REQUEST, "Expected 1 ASCII hex character (0-9, A-F)")
                    return
                with state._lock:
                    state.channel_hex = ch_text
                state.record_client(self.client_address[0], "POST", f"{path} ({ch_text})", 200)
                self._send_text(HTTPStatus.OK, f"OK: Channel={ch_text}")
                return

            if path == "/restore_defaults":
                state.restore_defaults()
                state.record_client(self.client_address[0], "POST", path, 200)
                self._send_text(HTTPStatus.OK, "OK: Defaults restored (Low-SOC=20%, faults cleared)")
                return

            self._send_text(HTTPStatus.NOT_FOUND, f"Not found: {path}")

    return InverterRequestHandler


def _make_cloud_handler(store: CloudSyncStore) -> type[BaseHTTPRequestHandler]:
    class CloudRequestHandler(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def log_message(self, format: str, *args: Any) -> None:  # noqa: A002
            pass

        def _send_bytes(self, status: int, content_type: str, data: bytes) -> None:
            self.send_response(status)
            self.send_header("Content-Type", content_type)
            self.send_header("Content-Length", str(len(data)))
            self.send_header("Cache-Control", "no-store")
            self.send_header("Connection", "close")
            self.end_headers()
            self.wfile.write(data)

        def _send_json(self, status: int, obj: Any) -> None:
            body = json.dumps(obj, separators=(",", ":")).encode("utf-8")
            self._send_bytes(status, "application/json; charset=utf-8", body)

        def _send_html(self, status: int, body_html: str) -> None:
            self._send_bytes(status, "text/html; charset=utf-8", body_html.encode("utf-8"))

        def _read_body(self) -> bytes:
            length_hdr = self.headers.get("Content-Length")
            if not length_hdr:
                return b""
            length = max(0, int(length_hdr))
            return self.rfile.read(length) if length > 0 else b""

        def do_GET(self) -> None:  # noqa: N802
            parsed = urlparse(self.path)
            path = parsed.path

            if path == "/":
                total, records = store.list_records()
                rows_html = []
                for rec in records:
                    raw_preview = html.escape(json.dumps(rec["raw_payload"], separators=(",", ":")))
                    if len(raw_preview) > 140:
                        raw_preview = raw_preview[:137] + "..."
                    rows_html.append(
                        "<tr>"
                        f"<td>{rec['seq']}</td>"
                        f"<td>{html.escape(str(rec['device_serial']))}</td>"
                        f"<td>{html.escape(str(rec['model_type']))}</td>"
                        f"<td>{html.escape(str(rec.get('gps_city') or '-'))}</td>"
                        f"<td>{html.escape(str(rec['timestamp']))}</td>"
                        f"<td>{html.escape(str(rec['received_at']))}</td>"
                        f"<td><code>{raw_preview}</code></td>"
                        "</tr>"
                    )
                table_body = "\n".join(rows_html) if rows_html else (
                    '<tr><td colspan="7" style="text-align:center;color:#9ca3af;">No telemetry records received yet.</td></tr>'
                )
                page = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>MAXXLION Indian Cloud Sync Mock</title>
<style>
  body {{ font-family: system-ui, sans-serif; background:#0b1117; color:#e5e7eb; margin:24px; }}
  .card {{ background:#111827; border:1px solid #1f2937; border-radius:12px; padding:18px; }}
  table {{ width:100%; border-collapse:collapse; margin-top:12px; font-size:13px; }}
  th, td {{ text-align:left; padding:8px; border-bottom:1px solid #1f2937; vertical-align:top; }}
  code {{ background:#1f2937; padding:2px 6px; border-radius:4px; word-break:break-all; }}
</style>
</head>
<body>
  <div class="card">
    <h1 style="margin-top:0;">Indian Cloud Telemetry Sync Mock</h1>
    <p>Endpoint: <code>POST /api/v1/telemetry/sync</code> &nbsp;|&nbsp; Total Received: <strong>{total}</strong> &nbsp;|&nbsp; Retained in Memory (max 50): <strong>{len(records)}</strong></p>
    <table>
      <thead>
        <tr><th>#</th><th>Device Serial</th><th>Model Type</th><th>City</th><th>Device Timestamp</th><th>Received UTC</th><th>Raw Payload</th></tr>
      </thead>
      <tbody>
        {table_body}
      </tbody>
    </table>
  </div>
</body>
</html>"""
                self._send_html(HTTPStatus.OK, page)
                return

            if path == "/api/v1/telemetry/logs":
                total, records = store.list_records()
                self._send_json(HTTPStatus.OK, {"total_received": total, "records": records})
                return

            self._send_json(HTTPStatus.NOT_FOUND, {"status": "error", "error": f"Not found: {path}"})

        def do_POST(self) -> None:  # noqa: N802
            parsed = urlparse(self.path)
            path = parsed.path

            if path == "/api/v1/telemetry/sync":
                raw_body = self._read_body()
                try:
                    payload = json.loads(raw_body.decode("utf-8"))
                except (UnicodeDecodeError, json.JSONDecodeError) as exc:
                    self._send_json(HTTPStatus.BAD_REQUEST, {"status": "error", "error": f"Invalid JSON: {exc}"})
                    return

                if not isinstance(payload, dict):
                    self._send_json(HTTPStatus.BAD_REQUEST, {"status": "error", "error": "JSON body must be an object"})
                    return

                try:
                    result = store.add_record(payload, self.client_address[0])
                except ValueError as exc:
                    self._send_json(HTTPStatus.BAD_REQUEST, {"status": "error", "error": str(exc)})
                    return

                self._send_json(HTTPStatus.OK, result)
                return

            self._send_json(HTTPStatus.NOT_FOUND, {"status": "error", "error": f"Not found: {path}"})

    return CloudRequestHandler


class VirtualHardwareCluster:
    """Manages both ThreadingHTTPServer instances (Inverter + Indian Cloud Sync)."""

    def __init__(
        self,
        host: str = "0.0.0.0",
        inverter_port: int = 8080,
        cloud_port: int = 8081,
        sync_clock: bool = False,
    ) -> None:
        self.host = host
        self.inverter_state = VirtualInverterState(sync_clock=sync_clock)
        self.cloud_store = CloudSyncStore(max_records=50)

        self.inverter_server = ThreadingHTTPServer(
            (host, inverter_port), _make_inverter_handler(self.inverter_state)
        )
        self.cloud_server = ThreadingHTTPServer(
            (host, cloud_port), _make_cloud_handler(self.cloud_store)
        )
        self.inverter_port = self.inverter_server.server_address[1]
        self.cloud_port = self.cloud_server.server_address[1]
        self._threads: list[threading.Thread] = []

    def start(self) -> None:
        for name, srv in (("virtual-inverter", self.inverter_server), ("virtual-cloud", self.cloud_server)):
            t = threading.Thread(target=srv.serve_forever, name=name, daemon=True)
            t.start()
            self._threads.append(t)

    def stop(self) -> None:
        self.inverter_server.shutdown()
        self.cloud_server.shutdown()
        self.inverter_server.server_close()
        self.cloud_server.server_close()
        for t in self._threads:
            t.join(timeout=2.0)
        self._threads.clear()

    def __enter__(self) -> "VirtualHardwareCluster":
        self.start()
        return self

    def __exit__(self, exc_type: Any, exc_val: Any, exc_tb: Any) -> None:
        self.stop()


def detect_lan_ipv4() -> str:
    """Best-effort detection of the host's primary LAN IPv4 address."""
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.connect(("8.8.8.8", 80))
            ip = s.getsockname()[0]
            if ip and not ip.startswith("127."):
                return ip
    except OSError:
        pass
    try:
        ip = socket.gethostbyname(socket.gethostname())
        if ip and not ip.startswith("127."):
            return ip
    except OSError:
        pass
    return "127.0.0.1"


def main() -> None:
    parser = argparse.ArgumentParser(description="MAXXLION Virtual Product & Cloud Sync Server")
    parser.add_argument("--host", default="0.0.0.0", help="Bind address (default: 0.0.0.0)")
    parser.add_argument("--inverter-port", type=int, default=8080, help="Inverter HTTP port (default: 8080)")
    parser.add_argument("--cloud-port", type=int, default=8081, help="Cloud sync HTTP port (default: 8081)")
    args = parser.parse_args()

    lan_ip = detect_lan_ipv4()
    cluster = VirtualHardwareCluster(
        host=args.host,
        inverter_port=args.inverter_port,
        cloud_port=args.cloud_port,
        sync_clock=True,
    )
    cluster.start()
    print(f"[virtual-hw] Elejoy PAB500W3V2M Virtual Inverter listening on http://{args.host}:{cluster.inverter_port}")
    print(f"[virtual-hw]   LAN URL (Android app Gateway URL): http://{lan_ip}:{cluster.inverter_port}")
    print(f"[virtual-hw] Indian Cloud Sync Mock listening on http://{args.host}:{cluster.cloud_port}")
    print(f"[virtual-hw]   LAN URL (Android app Cloud URL):   http://{lan_ip}:{cluster.cloud_port}")
    print("[virtual-hw] Press Ctrl+C to stop.")
    try:
        while True:
            time.sleep(1.0)
    except KeyboardInterrupt:
        print("\n[virtual-hw] Shutting down...")
    finally:
        cluster.stop()


if __name__ == "__main__":
    main()
