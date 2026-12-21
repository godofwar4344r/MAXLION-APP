// MAXXLION™ Smart Power Cloud API (Cloudflare Worker + D1)
// Endpoints:
//   GET  /api/v1/health
//   POST /api/v1/auth/signup
//   POST /api/v1/auth/login
//   GET  /api/v1/auth/me
//   PUT  /api/v1/auth/profile
//   POST /api/v1/auth/otp/send     (uses Brevo when BREVO_API_KEY secret is set; test_mode otherwise)
//   POST /api/v1/auth/otp/verify
//   POST /api/v1/devices/pair
//   GET  /api/v1/devices
//   POST /api/v1/telemetry/sync
//   GET  /api/v1/telemetry/latest?device_serial=...
//   GET  /api/v1/app/version       (Cloudflare In-App Updater metadata)
//   GET  /api/v1/app/download      (302 redirect to latest APK URL)

const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, PUT, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization",
};

const json = (data, status = 200) =>
  new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json", ...CORS },
  });

const enc = new TextEncoder();

function toHex(buf) {
  return [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

function fromHex(hex) {
  const bytes = new Uint8Array(hex.length / 2);
  for (let i = 0; i < bytes.length; i++) bytes[i] = parseInt(hex.slice(i * 2, i * 2 + 2), 16);
  return bytes;
}

function b64url(bytes) {
  let str = "";
  const arr = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  for (let i = 0; i < arr.length; i++) str += String.fromCharCode(arr[i]);
  return btoa(str).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function unb64url(str) {
  const pad = str.length % 4 ? "=".repeat(4 - (str.length % 4)) : "";
  const bin = atob(str.replace(/-/g, "+").replace(/_/g, "/") + pad);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function constantTimeEq(a, b) {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

function normalizePhone(raw) {
  const digits = String(raw || "").replace(/\D/g, "");
  return digits.length >= 10 ? digits.slice(-10) : digits;
}

function generateSixDigitOtp() {
  const arr = new Uint32Array(1);
  crypto.getRandomValues(arr);
  return String((arr[0] % 900000) + 100000);
}

async function sha256Hex(text) {
  const digest = await crypto.subtle.digest("SHA-256", enc.encode(text));
  return toHex(digest);
}

async function hashPassword(password, saltHex) {
  const salt = saltHex ? fromHex(saltHex) : crypto.getRandomValues(new Uint8Array(16));
  const key = await crypto.subtle.importKey("raw", enc.encode(password), "PBKDF2", false, ["deriveBits"]);
  const bits = await crypto.subtle.deriveBits(
    { name: "PBKDF2", salt, iterations: 100000, hash: "SHA-256" },
    key,
    256
  );
  return { hash: toHex(bits), salt: toHex(salt) };
}

async function signJwt(payload, secret) {
  const header = b64url(enc.encode(JSON.stringify({ alg: "HS256", typ: "JWT" })));
  const exp = Math.floor(Date.now() / 1000) + 60 * 60 * 24 * 30;
  const body = b64url(enc.encode(JSON.stringify({ ...payload, exp })));
  const data = header + "." + body;
  const key = await crypto.subtle.importKey("raw", enc.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = await crypto.subtle.sign("HMAC", key, enc.encode(data));
  return data + "." + b64url(sig);
}

async function verifyJwt(token, secret) {
  try {
    const parts = token.split(".");
    if (parts.length !== 3) return null;
    const data = parts[0] + "." + parts[1];
    const key = await crypto.subtle.importKey("raw", enc.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["verify"]);
    const ok = await crypto.subtle.verify("HMAC", key, unb64url(parts[2]), enc.encode(data));
    if (!ok) return null;
    const payload = JSON.parse(new TextDecoder().decode(unb64url(parts[1])));
    if (!payload.exp || payload.exp < Math.floor(Date.now() / 1000)) return null;
    return payload;
  } catch {
    return null;
  }
}

function serializeUser(u) {
  return {
    id: u.id,
    phone: u.phone,
    email: u.email,
    owner_name: u.owner_name || "",
    city: u.city || "Haldwani, Uttarakhand",
    email_verified: Boolean(u.email_verified),
  };
}

async function getAuthUser(request, env) {
  const auth = request.headers.get("Authorization") || "";
  if (!auth.startsWith("Bearer ")) return null;
  const payload = await verifyJwt(auth.slice(7).trim(), env.JWT_SECRET);
  if (!payload?.sub) return null;
  return await env.DB.prepare(
    "SELECT id, phone, email, owner_name, city, email_verified, created_at FROM users WHERE id = ?"
  ).bind(payload.sub).first();
}

async function readJsonLimited(request, maxBytes = 65536) {
  const cl = Number(request.headers.get("Content-Length") || 0);
  if (cl > maxBytes) throw new Error("Payload too large");
  const text = await request.text();
  if (text.length > maxBytes) throw new Error("Payload too large");
  return text ? JSON.parse(text) : {};
}

async function listUserDevices(env, userId) {
  const res = await env.DB.prepare(
    "SELECT id, device_serial, model_type, fw_front, fw_rear, paired_at FROM devices WHERE owner_id = ? ORDER BY paired_at DESC"
  ).bind(userId).all();
  return res.results || [];
}

async function sendBrevoEmail(env, toEmail, otpCode) {
  const senderEmail = env.OTP_SENDER_EMAIL || "no-reply@maxxlion.in";
  const resp = await fetch("https://api.brevo.com/v3/smtp/email", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "api-key": env.BREVO_API_KEY,
    },
    body: JSON.stringify({
      sender: { name: "MAXXLION App", email: senderEmail },
      to: [{ email: toEmail }],
      subject: `${otpCode} is your MAXXLION verification code`,
      htmlContent:
        `<div style="font-family:system-ui,sans-serif;max-width:440px;margin:0 auto;padding:24px;background:#080D10;color:#FCFDFF;border-radius:16px;">` +
        `<h2 style="margin:0 0 8px;">MA<span style="color:#DE0000;">XX</span>LION</h2>` +
        `<p style="color:#cbd5e1;font-size:14px;">Enter this 6-digit code to verify your email address:</p>` +
        `<div style="font-size:34px;font-weight:700;letter-spacing:8px;padding:16px;text-align:center;background:#12181D;border-radius:12px;margin:16px 0;color:#ffffff;">${otpCode}</div>` +
        `<p style="color:#94a3b8;font-size:12px;">This code expires in 10 minutes. If you did not request this, ignore this email.</p>` +
        `</div>`,
    }),
  });
  if (!resp.ok) {
    const body = await resp.text();
    throw new Error(`Brevo HTTP ${resp.status}: ${body.slice(0, 160)}`);
  }
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
    const url = new URL(request.url);
    const path = url.pathname;

    try {
      if (path === "/api/v1/health" && request.method === "GET") {
        await env.DB.prepare("SELECT 1 AS ok").first();
        return json({
          ok: true,
          service: "maxxlion-api",
          db: "connected",
          email_otp_mode: env.BREVO_API_KEY ? "brevo_live" : "test_mode",
          ts: new Date().toISOString(),
        });
      }

      if (path === "/api/v1/app/version" && request.method === "GET") {
        const latest = await env.DB.prepare(
          "SELECT version_code, version_name, apk_url, changelog, sha256, created_at FROM app_releases ORDER BY version_code DESC LIMIT 1"
        ).first();
        if (!latest) return json({ error: "No release published yet" }, 404);
        return json({
          version_code: latest.version_code,
          version_name: latest.version_name,
          apk_url: latest.apk_url,
          download_url: `${url.origin}/api/v1/app/download`,
          changelog: latest.changelog,
          sha256: latest.sha256,
          published_at: latest.created_at,
        });
      }

      if (path === "/api/v1/app/download" && request.method === "GET") {
        const latest = await env.DB.prepare(
          "SELECT apk_url FROM app_releases ORDER BY version_code DESC LIMIT 1"
        ).first();
        if (!latest?.apk_url) return json({ error: "No release available" }, 404);
        return Response.redirect(latest.apk_url, 302);
      }

      if (path === "/api/v1/auth/signup" && request.method === "POST") {
        const body = await readJsonLimited(request);
        const phone = normalizePhone(body.phone || body.mobile);
        const email = String(body.email || "").trim().toLowerCase();
        const password = String(body.password || "");
        const ownerName = String(body.owner_name || "").trim();
        const city = String(body.city || "Haldwani, Uttarakhand").trim();
        const initialDevice = String(body.device_serial || "").trim();

        if (phone.length < 10) return json({ error: "Enter a valid 10-digit mobile number." }, 400);
        if (!email.includes("@") || !email.includes(".")) return json({ error: "Enter a valid email address." }, 400);
        if (password.length < 6) return json({ error: "Password must be at least 6 characters." }, 400);

        const existing = await env.DB.prepare("SELECT id FROM users WHERE phone = ? OR email = ?").bind(phone, email).first();
        if (existing) return json({ error: "An account with this mobile or email already exists." }, 409);

        const userId = crypto.randomUUID();
        const { hash, salt } = await hashPassword(password);
        await env.DB.prepare(
          "INSERT INTO users (id, phone, email, password_hash, password_salt, owner_name, city, email_verified) VALUES (?, ?, ?, ?, ?, ?, ?, 0)"
        ).bind(userId, phone, email, hash, salt, ownerName, city).run();

        if (initialDevice.length >= 4) {
          await env.DB.prepare(
            "INSERT OR IGNORE INTO devices (id, device_serial, owner_id, model_type) VALUES (?, ?, ?, ?)"
          ).bind(crypto.randomUUID(), initialDevice, userId, "Inverter").run();
        }

        const token = await signJwt({ sub: userId, email, phone }, env.JWT_SECRET);
        const devices = await listUserDevices(env, userId);
        return json({
          token,
          user: { id: userId, phone, email, owner_name: ownerName, city, email_verified: false },
          devices,
        }, 201);
      }

      if (path === "/api/v1/auth/login" && request.method === "POST") {
        const body = await readJsonLimited(request);
        const rawId = String(body.identifier || body.email || body.phone || "").trim();
        const password = String(body.password || "");
        if (!rawId || !password) return json({ error: "Enter your phone/email and password." }, 400);

        const phone = normalizePhone(rawId);
        const email = rawId.toLowerCase();
        const user = await env.DB.prepare(
          "SELECT id, phone, email, password_hash, password_salt, owner_name, city, email_verified FROM users WHERE email = ? OR phone = ?"
        ).bind(email, phone || "__none__").first();
        if (!user) return json({ error: "Invalid phone/email or password." }, 401);
        const { hash } = await hashPassword(password, user.password_salt);
        if (!constantTimeEq(hash, user.password_hash)) return json({ error: "Invalid phone/email or password." }, 401);

        const token = await signJwt({ sub: user.id, email: user.email, phone: user.phone }, env.JWT_SECRET);
        const devices = await listUserDevices(env, user.id);
        return json({ token, user: serializeUser(user), devices });
      }

      if (path === "/api/v1/auth/me" && request.method === "GET") {
        const user = await getAuthUser(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const devices = await listUserDevices(env, user.id);
        return json({ user: serializeUser(user), devices });
      }

      if (path === "/api/v1/auth/profile" && request.method === "PUT") {
        const user = await getAuthUser(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const body = await readJsonLimited(request);
        const ownerName = String(body.owner_name ?? user.owner_name).trim();
        const city = String(body.city ?? user.city).trim();
        await env.DB.prepare("UPDATE users SET owner_name = ?, city = ? WHERE id = ?").bind(ownerName, city, user.id).run();
        return json({ user: serializeUser({ ...user, owner_name: ownerName, city }) });
      }

      // Send 6-digit Email OTP
      if (path === "/api/v1/auth/otp/send" && request.method === "POST") {
        const authUser = await getAuthUser(request, env);
        const body = await readJsonLimited(request);
        const email = String(body.email || authUser?.email || "").trim().toLowerCase();
        if (!email.includes("@") || !email.includes(".")) {
          return json({ error: "Enter a valid email address." }, 400);
        }

        const nowSec = Math.floor(Date.now() / 1000);
        const recent = await env.DB.prepare(
          "SELECT COUNT(*) AS cnt FROM otp_codes WHERE email = ? AND created_at > ?"
        ).bind(email, nowSec - 600).first();
        if ((recent?.cnt || 0) >= 5) {
          return json({ error: "Too many OTP requests. Wait a few minutes." }, 429);
        }

        const code = generateSixDigitOtp();
        const codeHash = await sha256Hex(`${email}:${code}`);
        await env.DB.prepare(
          "INSERT INTO otp_codes (id, email, code_hash, expires_at, attempts, used, created_at) VALUES (?, ?, ?, ?, 0, 0, ?)"
        ).bind(crypto.randomUUID(), email, codeHash, nowSec + 600, nowSec).run();

        if (env.BREVO_API_KEY) {
          await sendBrevoEmail(env, email, code);
          return json({ sent: true, email, delivery: "brevo_email", expires_in_sec: 600 });
        }

        return json({
          sent: true,
          email,
          delivery: "test_mode",
          test_otp: code,
          expires_in_sec: 600,
          message: "Test OTP mode active until BREVO_API_KEY secret is set in Cloudflare.",
        });
      }

      // Verify 6-digit Email OTP
      if (path === "/api/v1/auth/otp/verify" && request.method === "POST") {
        const authUser = await getAuthUser(request, env);
        const body = await readJsonLimited(request);
        const email = String(body.email || authUser?.email || "").trim().toLowerCase();
        const code = String(body.code || "").replace(/\D/g, "");
        if (!email || code.length !== 6) {
          return json({ error: "Enter the 6-digit OTP code." }, 400);
        }

        const nowSec = Math.floor(Date.now() / 1000);
        const row = await env.DB.prepare(
          "SELECT id, code_hash, expires_at, attempts, used FROM otp_codes WHERE email = ? AND used = 0 ORDER BY created_at DESC LIMIT 1"
        ).bind(email).first();

        if (!row) return json({ error: "No active OTP found. Tap Send OTP first." }, 400);
        if (row.expires_at < nowSec) return json({ error: "OTP expired. Request a new code." }, 400);
        if (row.attempts >= 5) return json({ error: "Too many wrong attempts. Request a new code." }, 429);

        const expectedHash = await sha256Hex(`${email}:${code}`);
        if (!constantTimeEq(expectedHash, row.code_hash)) {
          await env.DB.prepare("UPDATE otp_codes SET attempts = attempts + 1 WHERE id = ?").bind(row.id).run();
          return json({ error: "Invalid OTP code. Please try again." }, 400);
        }

        await env.DB.prepare("UPDATE otp_codes SET used = 1 WHERE id = ?").bind(row.id).run();
        await env.DB.prepare("UPDATE users SET email_verified = 1 WHERE email = ?").bind(email).run();
        const updatedUser = await env.DB.prepare(
          "SELECT id, phone, email, owner_name, city, email_verified FROM users WHERE email = ?"
        ).bind(email).first();

        return json({
          verified: true,
          email,
          user: updatedUser ? serializeUser(updatedUser) : null,
        });
      }

      if (path === "/api/v1/devices/pair" && request.method === "POST") {
        const user = await getAuthUser(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const body = await readJsonLimited(request);
        const serial = String(body.device_serial || "").trim();
        const modelType = String(body.model_type || "Inverter").trim();
        if (serial.length < 4) return json({ error: "Invalid device serial." }, 400);
        const existing = await env.DB.prepare("SELECT id, owner_id FROM devices WHERE device_serial = ?").bind(serial).first();
        if (existing && existing.owner_id !== user.id) {
          return json({ error: "This unit is already paired to another account." }, 409);
        }
        if (!existing) {
          await env.DB.prepare(
            "INSERT INTO devices (id, device_serial, owner_id, model_type, fw_front, fw_rear) VALUES (?, ?, ?, ?, ?, ?)"
          ).bind(crypto.randomUUID(), serial, user.id, modelType, body.fw_front || null, body.fw_rear || null).run();
        }
        const devices = await listUserDevices(env, user.id);
        return json({ paired: serial, devices });
      }

      if (path === "/api/v1/devices" && request.method === "GET") {
        const user = await getAuthUser(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const devices = await listUserDevices(env, user.id);
        return json({ devices });
      }

      if (path === "/api/v1/telemetry/sync" && request.method === "POST") {
        const user = await getAuthUser(request, env);
        const body = await readJsonLimited(request, 131072);
        const serial = String(body.device_serial || "").trim();
        if (!serial) return json({ error: "device_serial is required" }, 400);
        const modelType = String(body.model_type || "Inverter");
        const gpsCity = body.gps_city ? String(body.gps_city) : null;
        const recordedAt = String(body.timestamp || new Date().toISOString());
        const rawObj = body.raw_payload && typeof body.raw_payload === "object" ? body.raw_payload : {};
        const rawJson = JSON.stringify(rawObj);
        await env.DB.prepare(
          "INSERT INTO telemetry_snapshots (device_serial, owner_id, model_type, gps_city, recorded_at, raw_payload) VALUES (?, ?, ?, ?, ?, ?)"
        ).bind(serial, user?.id || null, modelType, gpsCity, recordedAt, rawJson).run();
        const e1 = Number(rawObj.Error || 0);
        const e2 = Number(rawObj.Err2dc || 0);
        const e3 = Number(rawObj.Err3pv || 0);
        if (e1 !== 0 || e2 !== 0 || e3 !== 0) {
          await env.DB.prepare(
            "INSERT INTO fault_logs (device_serial, owner_id, error_code, err2dc_code, err3pv_code, raw_payload) VALUES (?, ?, ?, ?, ?, ?)"
          ).bind(serial, user?.id || null, e1, e2, e3, rawJson).run();
        }
        return json({ ok: true, device_serial: serial, authenticated: !!user }, 201);
      }

      if (path === "/api/v1/telemetry/latest" && request.method === "GET") {
        const user = await getAuthUser(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const serial = url.searchParams.get("device_serial") || "";
        if (!serial) return json({ error: "device_serial query param required" }, 400);
        const owns = await env.DB.prepare("SELECT id FROM devices WHERE device_serial = ? AND owner_id = ?")
          .bind(serial, user.id).first();
        if (!owns) return json({ error: "Device not linked to this account" }, 403);
        const latest = await env.DB.prepare(
          "SELECT device_serial, model_type, gps_city, recorded_at, raw_payload, created_at FROM telemetry_snapshots WHERE device_serial = ? ORDER BY created_at DESC LIMIT 1"
        ).bind(serial).first();
        return json({ snapshot: latest ? { ...latest, raw_payload: JSON.parse(latest.raw_payload) } : null });
      }

      return json({ error: "Not found" }, 404);
    } catch (err) {
      console.error(JSON.stringify({ event: "api_error", path, message: String(err) }));
      return json({ error: String(err?.message || "Internal error") }, 500);
    }
  },
};
