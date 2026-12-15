#include <WiFi.h>
#include <HTTPClient.h>
#include <Wire.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include "MAX30105.h"

// ================= CAU HINH WIFI & CARENEST SERVER =================
const char* WIFI_SSID   = "phùng có ip4splus";
const char* WIFI_PASS   = "27012004";
// Thay bang IPv4 cua may tinh dang chay Tomcat neu doi mang Wi-Fi (lenh: ipconfig)
const char* SERVER_URL  = "http://172.20.10.10:9999/CareNest/api/iot-telemetry";
const char* DEVICE_CODE = "ANTAM-ESP32-01";
// ===================================================================

#define SOS_BTN_PIN 4
#define BUZZER_PIN  18
#define BUZZER_ACTIVE_LOW true // Doi thanh false neu coi keu o muc HIGH

const unsigned long SEND_INTERVAL_MS = 3000;

Adafruit_SSD1306 display(128, 64, &Wire, -1, 100000UL, 100000UL);
MAX30105 particleSensor;

const byte RATE_SIZE = 4;
byte rates[RATE_SIZE];
byte rateSpot = 0;
byte rateCount = 0;
unsigned long lastBeat = 0;
int beatAvg = 0;

// Bo loc bat nhip tim thich nghi + SpO2
int fingerWarmup = 0;
double dcIr = 0;
double acSmooth = 0;
double acPeak = 0, acValley = 0;
double lastAcSpan = 0;
bool aboveBeat = false;

double aveRed = 0, aveIr = 0;
double sumRedRMS = 0, sumIrRMS = 0;
int spo2SampleCount = 0;
int spo2Value = 0;

bool serverAlertActive = false;
bool sosLatchSent = false;
unsigned long lastSendTime = 0;

void setBuzzer(bool on) {
  if (BUZZER_ACTIVE_LOW) {
    digitalWrite(BUZZER_PIN, on ? LOW : HIGH);
  } else {
    digitalWrite(BUZZER_PIN, on ? HIGH : LOW);
  }
}

void beepAlertPattern() {
  for (int i = 0; i < 2; i++) {
    setBuzzer(true);
    delay(80);
    setBuzzer(false);
    delay(60);
  }
}

void resetMeasurements() {
  beatAvg = 0;
  spo2Value = 0;
  rateSpot = 0;
  rateCount = 0;
  fingerWarmup = 0;
  acSmooth = 0;
  acPeak = 0;
  acValley = 0;
  lastAcSpan = 0;
  aboveBeat = false;
  sumRedRMS = 0;
  sumIrRMS = 0;
  spo2SampleCount = 0;
  for (byte i = 0; i < RATE_SIZE; i++) rates[i] = 0;
}

void connectWifiBrief() {
  WiFi.mode(WIFI_STA);
  WiFi.setSleep(false); // Tat che do ngu modem WiFi de giam tre/timeout
  WiFi.setAutoReconnect(true);
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  Serial.printf("Dang ket noi WiFi: %s", WIFI_SSID);
  unsigned long startAttempt = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - startAttempt < 8000) {
    delay(300);
    Serial.print(".");
  }
  if (WiFi.status() == WL_CONNECTED) {
    Serial.printf("\n[OK] WiFi da ket noi! IP ESP32: %s\n", WiFi.localIP().toString().c_str());
  } else {
    Serial.println("\n[CANH BAO] Chua vao duoc WiFi — mach van do OLED offline va tu thu lai.");
  }
}

void postTelemetryToCareNest(int hr, int spo2, bool sos) {
  static unsigned long lastReconnectAttempt = 0;
  static byte consecutiveHttpFails = 0;
  if (WiFi.status() != WL_CONNECTED) {
    if (millis() - lastReconnectAttempt >= 10000) {
      lastReconnectAttempt = millis();
      WiFi.reconnect();
    }
    return;
  }
  HTTPClient http;
  http.setConnectTimeout(5000);
  http.setTimeout(5000);
  http.setReuse(false);
  if (!http.begin(SERVER_URL)) {
    return;
  }
  http.addHeader("Content-Type", "application/json");

  String payload = "{\"deviceCode\":\"";
  payload += DEVICE_CODE;
  payload += "\",\"heartRate\":";
  payload += hr;
  payload += ",\"spo2\":";
  payload += spo2;
  payload += ",\"sos\":";
  payload += (sos ? "true" : "false");
  payload += "}";

  int code = http.POST(payload);
  if (code > 0) {
    consecutiveHttpFails = 0;
    String resp = http.getString();
    Serial.printf("[HTTP %d] %s\n", code, resp.c_str());
    bool prevAlert = serverAlertActive;
    serverAlertActive = (resp.indexOf("\"alertActive\":true") >= 0);
    if (serverAlertActive && !prevAlert && !sos) {
      beepAlertPattern();
    }
  } else {
    consecutiveHttpFails++;
    Serial.printf("[HTTP LOI] %s (%d/3)\n", http.errorToString(code).c_str(), consecutiveHttpFails);
    if (consecutiveHttpFails >= 3) {
      consecutiveHttpFails = 0;
      Serial.println("[WiFi] Thu ket noi lai WiFi sau 3 lan HTTP loi lien tiep...");
      WiFi.disconnect(false);
      WiFi.reconnect();
    }
  }
  http.end();
  particleSensor.clearFIFO(); // Xoa mau cu bi don khi doi HTTP
  lastBeat = millis();        // Tranh tinh delta sai do tre HTTP WiFi
}

void setup() {
  Serial.begin(115200);
  delay(350);
  Serial.println("\n=== Khoi dong AnTamCare Watch (OLED + MAX30102 + WiFi Telemetry) ===");

  pinMode(SOS_BTN_PIN, INPUT_PULLUP);
  pinMode(BUZZER_PIN, OUTPUT);
  setBuzzer(false);

  Wire.begin(21, 22);
  Wire.setClock(100000);

  if (!display.begin(SSD1306_SWITCHCAPVCC, 0x3C, true, false)) {
    Serial.println("[LOI] Khong khoi tao duoc OLED SSD1306!");
  } else {
    Serial.println("[OK] OLED SSD1306 san sang!");
    display.clearDisplay();
    display.setTextColor(SSD1306_WHITE);
    display.setTextSize(1);
    display.setCursor(0, 0);
    display.println("AnTamCare Watch");
    display.setCursor(0, 20);
    display.println("Dang ket noi WiFi...");
    display.display();
  }

  connectWifiBrief();

  if (!particleSensor.begin(Wire, I2C_SPEED_STANDARD)) {
    Serial.println("[LOI] Khong tim thay GY-MAX30102 (0x57)!");
  } else {
    Serial.println("[OK] GY-MAX30102 san sang!");
    particleSensor.setup(0x24, 4, 2, 200, 411, 4096);
    particleSensor.setPulseAmplitudeRed(0x24);
    particleSensor.setPulseAmplitudeIR(0x24);
  }
}

void loop() {
  static long latestIr = 0;
  static bool fingerOn = false;

  particleSensor.check();
  while (particleSensor.available()) {
    uint32_t redValue = particleSensor.getFIFORed();
    uint32_t irValue  = particleSensor.getFIFOIR();
    particleSensor.nextSample();

    latestIr = (long)irValue;
    fingerOn = (irValue > 50000);

    if (fingerOn) {
      if (fingerWarmup < 20) {
        if (fingerWarmup == 0) {
          dcIr = irValue;
          aveRed = redValue;
          aveIr = irValue;
          lastBeat = millis();
        } else {
          dcIr = dcIr * 0.8 + (double)irValue * 0.2;
          aveRed = aveRed * 0.8 + (double)redValue * 0.2;
          aveIr = dcIr;
        }
        fingerWarmup++;
      } else {
        dcIr = dcIr * 0.94 + (double)irValue * 0.06;
        double acRaw = (double)irValue - dcIr;
        acSmooth = acSmooth * 0.65 + acRaw * 0.35;

        acPeak *= 0.985;
        acValley *= 0.985;
        if (acSmooth > acPeak) acPeak = acSmooth;
        if (acSmooth < acValley) acValley = acSmooth;
        lastAcSpan = acPeak - acValley;

        double triggerHigh = max(12.0, acPeak * 0.35);
        if (!aboveBeat && acSmooth > triggerHigh && lastAcSpan >= 25.0 && lastAcSpan <= 15000.0) {
          aboveBeat = true;
          unsigned long now = millis();
          unsigned long delta = now - lastBeat;
          lastBeat = now;

          if (delta >= 330 && delta <= 1500) {
            int bpm = (int)round(60000.0 / (double)delta);
            rates[rateSpot] = (byte)bpm;
            rateSpot = (rateSpot + 1) % RATE_SIZE;
            if (rateCount < RATE_SIZE) rateCount++;

            int sum = 0;
            for (byte x = 0; x < rateCount; x++) sum += rates[x];
            beatAvg = sum / rateCount;
          }
        } else if (aboveBeat && acSmooth < 0.0) {
          aboveBeat = false;
        }

        aveRed = aveRed * 0.98 + (double)redValue * 0.02;
        aveIr  = aveIr  * 0.98 + (double)irValue  * 0.02;
        sumRedRMS += ((double)redValue - aveRed) * ((double)redValue - aveRed);
        sumIrRMS  += ((double)irValue  - aveIr)  * ((double)irValue  - aveIr);
        spo2SampleCount++;

        if (spo2SampleCount >= 50) {
          if (lastAcSpan >= 25.0 && aveRed > 1.0 && aveIr > 1.0 && sumIrRMS > 0.0) {
            double r = (sqrt(sumRedRMS / 50.0) / aveRed) / (sqrt(sumIrRMS / 50.0) / aveIr);
            int est = (int)round(110.0 - 25.0 * r);
            if (est >= 80 && est <= 100) spo2Value = est;
          }
          sumRedRMS = 0;
          sumIrRMS = 0;
          spo2SampleCount = 0;
        }
      }
    } else {
      resetMeasurements();
      serverAlertActive = false;
      dcIr = irValue;
      aveRed = redValue;
      aveIr = irValue;
    }
  }

  bool sosPressed = (digitalRead(SOS_BTN_PIN) == LOW);
  setBuzzer(sosPressed);

  if (sosPressed && !sosLatchSent) {
    sosLatchSent = true;
    postTelemetryToCareNest(beatAvg, spo2Value, true);
    lastSendTime = millis();
  } else if (!sosPressed) {
    sosLatchSent = false;
  }

  // Chi gui tu dong sau khi da bat du >= 3 nhip on dinh de loc nhieu luc moi cham tay
  if (beatAvg > 0 && rateCount >= 3 && millis() - lastSendTime >= SEND_INTERVAL_MS) {
    postTelemetryToCareNest(beatAvg, spo2Value, false);
    lastSendTime = millis();
  }

  static unsigned long lastDraw = 0;
  static bool lastSos = false;
  if (millis() - lastDraw > 800 || sosPressed != lastSos) {
    lastDraw = millis();
    lastSos = sosPressed;
    Serial.printf("IR=%ld | AC=%.0f | BPM=%d | SpO2=%d%% | SOS=%d | WiFi=%s\n",
                  latestIr, lastAcSpan, beatAvg, spo2Value, sosPressed,
                  WiFi.status() == WL_CONNECTED ? "OK" : "OFF");

    display.clearDisplay();
    display.setTextSize(1);
    display.setCursor(0, 0);
    display.print("AnTamCare");
    display.setCursor(92, 0);
    display.print(WiFi.status() == WL_CONNECTED ? "W:OK" : "W:--");
    display.drawLine(0, 11, 127, 11, SSD1306_WHITE);

    if (sosPressed) {
      display.setTextSize(2);
      display.setCursor(10, 26);
      display.println("SOS!!!");
    } else if (serverAlertActive) {
      display.setTextSize(1);
      display.setCursor(0, 16);
      display.println("! CANH BAO NHIP TIM !");
      display.setTextSize(2);
      display.setCursor(0, 32);
      display.printf("HR:%d O2:%d", beatAvg, spo2Value);
    } else if (!fingerOn) {
      display.setTextSize(1);
      display.setCursor(0, 28);
      display.println("Dat nhe ngon tay len");
      display.setCursor(0, 42);
      display.println("cam bien de do...");
    } else {
      display.setTextSize(2);
      display.setCursor(0, 20);
      display.print("HR: ");
      if (beatAvg > 0) display.print(beatAvg); else display.print("--");
      display.println(" bpm");

      display.setCursor(0, 44);
      display.print("O2: ");
      if (spo2Value > 0) { display.print(spo2Value); display.print("%"); } else display.print("--%");
    }
    display.display();
  }
}
