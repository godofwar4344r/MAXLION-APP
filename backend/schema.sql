-- MAXXLION™ Cloud Backend Schema (Cloudflare D1 / SQLite)

CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,
  phone TEXT UNIQUE NOT NULL,
  email TEXT UNIQUE NOT NULL,
  password_hash TEXT NOT NULL,
  password_salt TEXT NOT NULL,
  owner_name TEXT NOT NULL DEFAULT '',
  city TEXT NOT NULL DEFAULT 'Haldwani, Uttarakhand',
  created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS devices (
  id TEXT PRIMARY KEY,
  device_serial TEXT UNIQUE NOT NULL,
  owner_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  model_type TEXT NOT NULL DEFAULT 'Inverter',
  fw_front TEXT,
  fw_rear TEXT,
  paired_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS telemetry_snapshots (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  device_serial TEXT NOT NULL,
  owner_id TEXT,
  model_type TEXT NOT NULL DEFAULT 'Inverter',
  gps_city TEXT,
  recorded_at TEXT NOT NULL,
  raw_payload TEXT NOT NULL,
  created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE INDEX IF NOT EXISTS idx_telemetry_serial_time
  ON telemetry_snapshots(device_serial, created_at DESC);

CREATE TABLE IF NOT EXISTS fault_logs (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  device_serial TEXT NOT NULL,
  owner_id TEXT,
  error_code INTEGER NOT NULL DEFAULT 0,
  err2dc_code INTEGER NOT NULL DEFAULT 0,
  err3pv_code INTEGER NOT NULL DEFAULT 0,
  raw_payload TEXT NOT NULL,
  created_at TEXT NOT NULL DEFAULT (datetime('now'))
);
