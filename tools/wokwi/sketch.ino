/*
 * MAXXLION Smart Power — Elejoy PAB500W3V2M Virtual Inverter Firmware (Wokwi ESP32-C3)
 *
 * Hardware Wiring (Safe ESPC3-05-N4 GPIOs; avoids strapping pins 2, 8, 9):
 *   ILI9341 CS   -> GPIO7
 *   ILI9341 DC   -> GPIO5
 *   ILI9341 RST  -> GPIO3
 *   ILI9341 MOSI -> GPIO6
 *   ILI9341 SCLK -> GPIO4
 *   Buzzer (+)   -> GPIO10
 *
 * HTTP Server on port 8080:
 *   GET  /get_current_params
 *   GET  /read_version        (exact 40 bytes)
 *   POST /soc_set             (raw ASCII 0..100)
 *   POST /restore_defaults
 *   GET  /sim/fault?on=1|0
 *   GET  /
 */

#include <Arduino.h>
#include <SPI.h>
#include <WiFi.h>
#include <WebServer.h>
#include <Adafruit_GFX.h>
#include <Adafruit_ILI9341.h>
#include <math.h>

// Safe ESP32-C3 pin assignments (avoiding strapping pins GPIO2, GPIO8, GPIO9)
static constexpr int PIN_CS     = 7;
static constexpr int PIN_DC     = 5;
static constexpr int PIN_RST    = 3;
static constexpr int PIN_MOSI   = 6;
static constexpr int PIN_SCLK   = 4;
static constexpr int PIN_BUZZER = 10;

// 40-byte firmware version: [0..10] front, [10..20] rear, [20..40] checksums
static const char* VERSION_40B = "MXL-F2.40 PAB500-R12A7F912C409B8E11D3A02";

// Colors for 2.4" LCD dashboard
static constexpr uint16_t COL_BG      = 0x0861; // #0B1117 deep slate
static constexpr uint16_t COL_CARD    = 0x10C4; // #111827 elevated card
static constexpr uint16_t COL_BORDER  = 0x2187; // slate border
static constexpr uint16_t COL_TEXT    = 0xF7BE; // off-white
static constexpr uint16_t COL_MUTED   = 0x94B2; // muted gray
static constexpr uint16_t COL_SOLAR   = 0xFCE0; // amber #F59E0B
static constexpr uint16_t COL_BAT     = 0x15D0; // emerald #10B981
static constexpr uint16_t COL_AC      = 0x0D3D; // cyan #0EA5E9
static constexpr uint16_t COL_GRID    = 0xA2BF; // violet
static constexpr uint16_t COL_FAULT   = 0xF800; // red

Adafruit_ILI9341 tft(PIN_CS, PIN_DC, PIN_RST);
WebServer server(8080);

// Mutable inverter state
int  lowSocPercent = 20;
bool faultInjected = false;
int  errorCode     = 0;
int  err2dcCode    = 0;
int  err3pvCode    = 0;
uint16_t dcStateBits = (1 << 0) | (1 << 3) | (1 << 13); // Inverter + PV Chg + AUTO = 8201

// Latest telemetry snapshot (raw protocol ints)
struct TelemetryRaw {
  int vAc;
  int iAc;
  int fOut;
  int power;
  int powerDisplay;
  int vBat;
  int iBat;
  int socBat;
  int vpvi;
  int ppvo;
  int vacGrid;
  int tempBat;
  int tempIgbt;
};

TelemetryRaw liveRaw;
uint32_t simTick = 0;
unsigned long lastSampleMs = 0;
unsigned long lastBeepMs   = 0;
bool lcdStaticDrawn = false;
String activeIpStr = "0.0.0.0";

void updateTelemetrySample() {
  simTick++;
  float phase = simTick * 0.25f;
  float wave = sinf(phase);
  float waveFast = cosf(phase * 1.7f);

  liveRaw.vAc = (int)lroundf(2304.0f + 6.0f * waveFast);
  liveRaw.power = constrain((int)lroundf(320.0f + 35.0f * wave), 40, 500);
  liveRaw.iAc = (int)lroundf(((float)liveRaw.power / (liveRaw.vAc / 10.0f)) * 100.0f);
  liveRaw.fOut = (int)lroundf(5000.0f + 3.0f * waveFast);
  liveRaw.powerDisplay = constrain(liveRaw.power, 0, 500);

  liveRaw.ppvo = max(0, (int)lroundf(415.0f + 45.0f * sinf(phase * 0.7f)));
  liveRaw.vpvi = liveRaw.ppvo > 0 ? (int)lroundf(384.0f + 5.0f * wave) : 0;

  liveRaw.vBat = (int)lroundf(1328.0f + 8.0f * wave);
  int netWatts = liveRaw.ppvo - liveRaw.power;
  liveRaw.iBat = (int)lroundf(((float)netWatts / (liveRaw.vBat / 100.0f)) * 100.0f);

  int baseSoc = (int)lroundf(840.0f + 12.0f * sinf(phase * 0.25f));
  liveRaw.socBat = constrain(max(baseSoc, lowSocPercent * 10), 0, 1000);

  liveRaw.vacGrid = (int)lroundf(2285.0f + 12.0f * waveFast);
  liveRaw.tempBat = (int)lroundf(31.0f + 1.0f * wave);
  liveRaw.tempIgbt = (int)lroundf(42.0f + 2.0f * waveFast);
}

void drawLcdStaticFrame() {
  tft.fillScreen(COL_BG);
  tft.drawRect(0, 0, 320, 240, COL_BORDER);

  // Header bar
  tft.fillRect(2, 2, 316, 28, COL_CARD);
  tft.setTextColor(COL_TEXT, COL_CARD);
  tft.setTextSize(1);
  tft.setCursor(10, 12);
  tft.print("MAXXLION PAB500W3V2M");

  // 4 Bento Cards (2x2)
  // Top-Left: Solar PV
  tft.fillRoundRect(8, 36, 148, 82, 8, COL_CARD);
  tft.drawRoundRect(8, 36, 148, 82, 8, COL_BORDER);
  tft.setTextColor(COL_SOLAR, COL_CARD);
  tft.setCursor(16, 44);
  tft.print("SOLAR PV");

  // Top-Right: Battery Bank
  tft.fillRoundRect(164, 36, 148, 82, 8, COL_CARD);
  tft.drawRoundRect(164, 36, 148, 82, 8, COL_BORDER);
  tft.setTextColor(COL_BAT, COL_CARD);
  tft.setCursor(172, 44);
  tft.print("BATTERY LiFePO4");

  // Bottom-Left: AC Output
  tft.fillRoundRect(8, 124, 148, 82, 8, COL_CARD);
  tft.drawRoundRect(8, 124, 148, 82, 8, COL_BORDER);
  tft.setTextColor(COL_AC, COL_CARD);
  tft.setCursor(16, 132);
  tft.print("AC OUTPUT");

  // Bottom-Right: Grid & Thermal
  tft.fillRoundRect(164, 124, 148, 82, 8, COL_CARD);
  tft.drawRoundRect(164, 124, 148, 82, 8, COL_BORDER);
  tft.setTextColor(COL_GRID, COL_CARD);
  tft.setCursor(172, 132);
  tft.print("GRID & THERMAL");

  // Footer bar
  tft.fillRect(2, 212, 316, 26, COL_CARD);
  lcdStaticDrawn = true;
}

void renderLcdDynamicValues() {
  if (!lcdStaticDrawn) {
    drawLcdStaticFrame();
  }

  char buf[48];

  // Header status badge + IP
  tft.fillRect(156, 6, 156, 20, COL_CARD);
  tft.setTextSize(1);
  tft.setCursor(158, 12);
  tft.setTextColor(COL_MUTED, COL_CARD);
  tft.print(activeIpStr.c_str());

  tft.fillRoundRect(256, 6, 56, 20, 4, faultInjected ? COL_FAULT : COL_BAT);
  tft.setTextColor(COL_BG, faultInjected ? COL_FAULT : COL_BAT);
  tft.setCursor(264, 12);
  tft.print(faultInjected ? "FAULT!" : "NORMAL");

  // Solar PV
  tft.fillRect(14, 58, 136, 52, COL_CARD);
  tft.setTextSize(2);
  tft.setTextColor(COL_TEXT, COL_CARD);
  tft.setCursor(16, 60);
  snprintf(buf, sizeof(buf), "%d W", liveRaw.ppvo);
  tft.print(buf);
  tft.setTextSize(1);
  tft.setTextColor(COL_MUTED, COL_CARD);
  tft.setCursor(16, 90);
  snprintf(buf, sizeof(buf), "Vpvi: %.1f V", liveRaw.vpvi / 10.0f);
  tft.print(buf);

  // Battery Bank
  tft.fillRect(170, 58, 136, 52, COL_CARD);
  tft.setTextSize(2);
  tft.setTextColor(COL_TEXT, COL_CARD);
  tft.setCursor(172, 60);
  snprintf(buf, sizeof(buf), "%.1f%%", liveRaw.socBat / 10.0f);
  tft.print(buf);
  tft.setTextSize(1);
  tft.setTextColor(COL_MUTED, COL_CARD);
  tft.setCursor(172, 86);
  snprintf(buf, sizeof(buf), "%.2fV %+.2fA", liveRaw.vBat / 100.0f, liveRaw.iBat / 100.0f);
  tft.print(buf);
  // SOC bar
  int socW = constrain((liveRaw.socBat * 128) / 1000, 0, 128);
  tft.fillRect(172, 102, 128, 6, COL_BG);
  tft.fillRect(172, 102, socW, 6, COL_BAT);

  // AC Output
  tft.fillRect(14, 146, 136, 52, COL_CARD);
  tft.setTextSize(2);
  tft.setTextColor(COL_TEXT, COL_CARD);
  tft.setCursor(16, 148);
  snprintf(buf, sizeof(buf), "%d W", liveRaw.power);
  tft.print(buf);
  tft.setTextSize(1);
  tft.setTextColor(COL_MUTED, COL_CARD);
  tft.setCursor(16, 174);
  snprintf(buf, sizeof(buf), "%.1fV %.2fHz", liveRaw.vAc / 10.0f, liveRaw.fOut / 100.0f);
  tft.print(buf);
  tft.setCursor(16, 188);
  snprintf(buf, sizeof(buf), "Load: %.0f%% (%.2fA)", liveRaw.powerDisplay / 5.0f, liveRaw.iAc / 100.0f);
  tft.print(buf);

  // Grid & Thermal
  tft.fillRect(170, 146, 136, 52, COL_CARD);
  tft.setTextSize(2);
  tft.setTextColor(COL_TEXT, COL_CARD);
  tft.setCursor(172, 148);
  snprintf(buf, sizeof(buf), "%.1f V", liveRaw.vacGrid / 10.0f);
  tft.print(buf);
  tft.setTextSize(1);
  tft.setTextColor(COL_MUTED, COL_CARD);
  tft.setCursor(172, 174);
  snprintf(buf, sizeof(buf), "Bat:%dC IGBT:%dC", liveRaw.tempBat, liveRaw.tempIgbt);
  tft.print(buf);
  tft.setCursor(172, 188);
  snprintf(buf, sizeof(buf), "Err:%d DC:%d PV:%d", errorCode, err2dcCode, err3pvCode);
  tft.print(buf);

  // Footer
  tft.fillRect(6, 216, 308, 18, COL_CARD);
  tft.setTextSize(1);
  tft.setTextColor(COL_MUTED, COL_CARD);
  tft.setCursor(10, 221);
  snprintf(buf, sizeof(buf), "LowSOC:%d%%  DCState:0x%04X  FW:MXL-F2.40", lowSocPercent, dcStateBits);
  tft.print(buf);
}

void handleGetCurrentParams() {
  char json[384];
  snprintf(
    json, sizeof(json),
    "{\"V_ac\":%d,\"I_ac\":%d,\"Fout\":%d,\"Power\":%d,\"Power_display\":%d,"
    "\"V_bat\":%d,\"I_bat\":%d,\"Soc_bat\":%d,\"Vpvi\":%d,\"Ppvo\":%d,"
    "\"Vac\":%d,\"TempBattery\":%d,\"Tigbt\":%d,\"DCState\":%u,"
    "\"Error\":%d,\"Err2dc\":%d,\"Err3pv\":%d,\"SimLowSoc\":%d}",
    liveRaw.vAc, liveRaw.iAc, liveRaw.fOut, liveRaw.power, liveRaw.powerDisplay,
    liveRaw.vBat, liveRaw.iBat, liveRaw.socBat, liveRaw.vpvi, liveRaw.ppvo,
    liveRaw.vacGrid, liveRaw.tempBat, liveRaw.tempIgbt, dcStateBits,
    errorCode, err2dcCode, err3pvCode, lowSocPercent
  );
  server.send(200, "application/json", json);
}

void handleReadVersion() {
  server.send(200, "text/plain", VERSION_40B);
}

void handleSocSet() {
  String body = server.arg("plain");
  body.trim();
  if (body.length() == 0 && server.hasArg("soc")) {
    body = server.arg("soc");
    body.trim();
  }
  if (body.length() == 0) {
    server.send(400, "text/plain", "Empty Low-SOC payload");
    return;
  }
  for (size_t i = 0; i < body.length(); i++) {
    if (!isDigit(body[i])) {
      server.send(400, "text/plain", "Invalid integer");
      return;
    }
  }
  int val = body.toInt();
  if (val < 0 || val > 100) {
    server.send(400, "text/plain", "Low-SOC out of range 0..100");
    return;
  }
  lowSocPercent = val;
  tone(PIN_BUZZER, 1800, 70);
  renderLcdDynamicValues();
  server.send(200, "text/plain", "OK: Low-SOC=" + String(lowSocPercent) + "%");
}

void handleRestoreDefaults() {
  lowSocPercent = 20;
  faultInjected = false;
  errorCode = 0;
  err2dcCode = 0;
  err3pvCode = 0;
  dcStateBits = (1 << 0) | (1 << 3) | (1 << 13);
  noTone(PIN_BUZZER);
  tone(PIN_BUZZER, 2200, 80);
  renderLcdDynamicValues();
  server.send(200, "text/plain", "OK: Defaults restored (Low-SOC=20%, faults cleared)");
}

void handleSimFault() {
  if (!server.hasArg("on")) {
    server.send(400, "text/plain", "Missing 'on=1' or 'on=0'");
    return;
  }
  String on = server.arg("on");
  on.trim();
  if (on == "1" || on == "true") {
    faultInjected = true;
    errorCode = 12;
    err2dcCode = 4;
    err3pvCode = 0;
  } else if (on == "0" || on == "false") {
    faultInjected = false;
    errorCode = 0;
    err2dcCode = 0;
    err3pvCode = 0;
    noTone(PIN_BUZZER);
  } else {
    server.send(400, "text/plain", "Invalid 'on' parameter");
    return;
  }
  renderLcdDynamicValues();
  String resp = "{\"fault_injected\":" + String(faultInjected ? "true" : "false") +
                ",\"Error\":" + String(errorCode) +
                ",\"Err2dc\":" + String(err2dcCode) +
                ",\"Err3pv\":" + String(err3pvCode) + "}";
  server.send(200, "application/json", resp);
}

void handleRootHtml() {
  String page = "<!doctype html><html><head><meta charset='utf-8'><title>PAB500W3V2M Wokwi Node</title></head>"
                "<body style='font-family:sans-serif;background:#0b1117;color:#e5e7eb;padding:20px;'>"
                "<h2>MAXXLION Elejoy PAB500W3V2M (ESP32-C3 Wokwi)</h2>"
                "<p>Low-SOC: " + String(lowSocPercent) + "% | Fault: " + String(faultInjected ? "ACTIVE" : "NORMAL") + "</p>"
                "<p><a href='/sim/fault?on=1' style='color:#f87171;'>Inject Fault</a> | "
                "<a href='/sim/fault?on=0' style='color:#34d399;'>Clear Fault</a> | "
                "<a href='/get_current_params' style='color:#38bdf8;'>/get_current_params</a> | "
                "<a href='/read_version' style='color:#38bdf8;'>/read_version</a></p>"
                "</body></html>";
  server.send(200, "text/html", page);
}

void setup() {
  Serial.begin(115200);
  pinMode(PIN_BUZZER, OUTPUT);
  digitalWrite(PIN_BUZZER, LOW);

  // Initialize SPI with safe ESP32-C3 pins and ILI9341 2.4" LCD
  SPI.begin(PIN_SCLK, -1, PIN_MOSI, PIN_CS);
  tft.begin();
  tft.setRotation(1); // 320x240 landscape
  drawLcdStaticFrame();

  // Connect to Wokwi WiFi guest network (fallback to SoftAP if unavailable)
  WiFi.mode(WIFI_STA);
  WiFi.begin("Wokwi-GUEST", "", 6);
  unsigned long wifiStart = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - wifiStart < 8000) {
    delay(200);
  }
  if (WiFi.status() == WL_CONNECTED) {
    activeIpStr = WiFi.localIP().toString();
    Serial.print("WiFi connected, IP: ");
    Serial.println(activeIpStr);
  } else {
    WiFi.mode(WIFI_AP);
    WiFi.softAP("PAB500W3V2M_SIM");
    activeIpStr = WiFi.softAPIP().toString();
    Serial.print("SoftAP started, IP: ");
    Serial.println(activeIpStr);
  }

  server.on("/", HTTP_GET, handleRootHtml);
  server.on("/get_current_params", HTTP_GET, handleGetCurrentParams);
  server.on("/read_version", HTTP_GET, handleReadVersion);
  server.on("/soc_set", HTTP_POST, handleSocSet);
  server.on("/restore_defaults", HTTP_POST, handleRestoreDefaults);
  server.on("/sim/fault", HTTP_GET, handleSimFault);
  server.begin();
  Serial.println("HTTP server started on port 8080");

  updateTelemetrySample();
  renderLcdDynamicValues();
  tone(PIN_BUZZER, 2000, 90);
}

void loop() {
  server.handleClient();

  unsigned long now = millis();
  if (now - lastSampleMs >= 1000) {
    lastSampleMs = now;
    updateTelemetrySample();
    renderLcdDynamicValues();
  }

  // Periodic alarm pulse on GPIO10 when fault is active
  if (faultInjected && (now - lastBeepMs >= 1500)) {
    lastBeepMs = now;
    tone(PIN_BUZZER, 2400, 180);
  }
}
