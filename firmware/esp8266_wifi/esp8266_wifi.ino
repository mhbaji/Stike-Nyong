// Stike Nyong example firmware: ESP8266 (NodeMCU / Wemos D1 mini) over Wi-Fi.
// The board makes its own Wi-Fi network. Join it from the phone, then in the app choose
// Wi-Fi, IP 192.168.4.1, port 8888, and tap Connect (TCP).
//
// Protocol: see docs/PROTOCOL.md.
// Wiring (two L298N channels or two small H-bridges):
//   Drive motor (rear wheels)    -> channel A: IN1, IN2, ENA
//   Steering motor (front wheels) -> channel B: IN3, IN4, ENB
//   Lights: LED + resistor.  Horn: active buzzer.
// Button 1 = lights on/off, button 2 = horn, button 3 = slow/full speed.

#include <ESP8266WiFi.h>

const char* WIFI_SSID = "StikeNyong-Car";
const char* WIFI_PASSWORD = "12345678";   // at least 8 characters; change it
const uint16_t PORT = 8888;

// NodeMCU pin names. D3, D4 and D8 are boot-sensitive, so they are used only for light and horn.
const int PIN_DRIVE_IN1 = D2;
const int PIN_DRIVE_IN2 = D5;
const int PIN_DRIVE_EN = D1;
const int PIN_STEER_IN1 = D7;
const int PIN_STEER_IN2 = D0;
const int PIN_STEER_EN = D6;
const int PIN_LIGHT = LED_BUILTIN;   // on the ESP8266 this LED is lit by LOW
const int PIN_HORN = D8;
const int LIGHT_ON = LOW;
const int LIGHT_OFF = HIGH;

void setupPwm() { analogWriteRange(255); }
void pwmWrite(int pin, int value) { analogWrite(pin, value); }

// ---------------------------------------------------------------------------
// Characters: must match the app's Settings (these are the app's defaults).
// ---------------------------------------------------------------------------
const char CH_GAS = 'F';
const char CH_BRAKE = 'B';
const char CH_THROTTLE_NEUTRAL = 'S';
const char CH_LEFT = 'L';
const char CH_RIGHT = 'R';
const char CH_STEER_NEUTRAL = 'C';
const char CH_BUTTON[3] = {'1', '2', '3'};

// ---------------------------------------------------------------------------
// Safety.
// The car always stops when the connection drops (where the board can tell).
// STREAM_TIMEOUT_MS: stop when nothing arrives for this long. Use 500 ONLY when the app is in
// "Stream" send mode. In the app's default "On press" mode a held control is not repeated, so
// leave this at 0 or the car would stop while you are still holding Gas.
// ---------------------------------------------------------------------------
const unsigned long STREAM_TIMEOUT_MS = 0;

// Buttons: the app sends a button's character when pressed (and keeps repeating it in Stream mode).
// Repeats closer together than this count as one press.
const unsigned long BUTTON_REPEAT_MS = 400;
const unsigned long HORN_MS = 250;

const uint8_t SPEED_FULL = 255;
const uint8_t SPEED_SLOW = 140;

int driveDir = 0;   // 1 forward, -1 reverse, 0 stopped
int steerDir = 0;   // 1 right, -1 left, 0 straight
bool slowMode = false;
bool lightsOn = false;
unsigned long lastByteAt = 0;
unsigned long lastButtonAt[3] = {0, 0, 0};
unsigned long hornUntil = 0;

void applyDrive() {
  if (driveDir > 0) {
    digitalWrite(PIN_DRIVE_IN1, HIGH);
    digitalWrite(PIN_DRIVE_IN2, LOW);
    pwmWrite(PIN_DRIVE_EN, slowMode ? SPEED_SLOW : SPEED_FULL);
  } else if (driveDir < 0) {
    digitalWrite(PIN_DRIVE_IN1, LOW);
    digitalWrite(PIN_DRIVE_IN2, HIGH);
    pwmWrite(PIN_DRIVE_EN, slowMode ? SPEED_SLOW : SPEED_FULL);
  } else {
    digitalWrite(PIN_DRIVE_IN1, LOW);
    digitalWrite(PIN_DRIVE_IN2, LOW);
    pwmWrite(PIN_DRIVE_EN, 0);
  }
}

void applySteer() {
  if (steerDir > 0) {
    digitalWrite(PIN_STEER_IN1, HIGH);
    digitalWrite(PIN_STEER_IN2, LOW);
    pwmWrite(PIN_STEER_EN, SPEED_FULL);
  } else if (steerDir < 0) {
    digitalWrite(PIN_STEER_IN1, LOW);
    digitalWrite(PIN_STEER_IN2, HIGH);
    pwmWrite(PIN_STEER_EN, SPEED_FULL);
  } else {
    digitalWrite(PIN_STEER_IN1, LOW);
    digitalWrite(PIN_STEER_IN2, LOW);
    pwmWrite(PIN_STEER_EN, 0);
  }
}

void applyLights() {
  digitalWrite(PIN_LIGHT, lightsOn ? LIGHT_ON : LIGHT_OFF);
}

void stopAll() {
  driveDir = 0;
  steerDir = 0;
  applyDrive();
  applySteer();
}

void setupCar() {
  pinMode(PIN_DRIVE_IN1, OUTPUT);
  pinMode(PIN_DRIVE_IN2, OUTPUT);
  pinMode(PIN_STEER_IN1, OUTPUT);
  pinMode(PIN_STEER_IN2, OUTPUT);
  pinMode(PIN_LIGHT, OUTPUT);
  pinMode(PIN_HORN, OUTPUT);
  setupPwm();
  stopAll();
  applyLights();
  digitalWrite(PIN_HORN, LOW);
  lastByteAt = millis();
}

// A button counts once per press, even when Stream mode repeats its character.
bool buttonPressed(int i) {
  unsigned long now = millis();
  bool fresh = (now - lastButtonAt[i]) > BUTTON_REPEAT_MS;
  lastButtonAt[i] = now;
  return fresh;
}

// Call once for every character that arrives. Line breaks and unknown characters are ignored.
void handleChar(int c) {
  lastByteAt = millis();
  if (c == CH_GAS) {
    driveDir = 1;
    applyDrive();
  } else if (c == CH_BRAKE) {
    driveDir = -1;
    applyDrive();
  } else if (c == CH_THROTTLE_NEUTRAL) {
    driveDir = 0;
    applyDrive();
  } else if (c == CH_LEFT) {
    steerDir = -1;
    applySteer();
  } else if (c == CH_RIGHT) {
    steerDir = 1;
    applySteer();
  } else if (c == CH_STEER_NEUTRAL) {
    steerDir = 0;
    applySteer();
  } else if (c == CH_BUTTON[0]) {
    if (buttonPressed(0)) {          // button 1: lights on / off
      lightsOn = !lightsOn;
      applyLights();
    }
  } else if (c == CH_BUTTON[1]) {
    if (buttonPressed(1)) {          // button 2: horn
      hornUntil = millis() + HORN_MS;
      digitalWrite(PIN_HORN, HIGH);
    }
  } else if (c == CH_BUTTON[2]) {
    if (buttonPressed(2)) {          // button 3: slow / full speed
      slowMode = !slowMode;
      applyDrive();
    }
  }
}

// Call every pass through loop().
void tickCar() {
  unsigned long now = millis();
  if (hornUntil != 0 && (long)(now - hornUntil) >= 0) {
    digitalWrite(PIN_HORN, LOW);
    hornUntil = 0;
  }
  if (STREAM_TIMEOUT_MS > 0 && (driveDir != 0 || steerDir != 0) &&
      (now - lastByteAt) > STREAM_TIMEOUT_MS) {
    stopAll();
  }
}

WiFiServer server(PORT);
WiFiClient client;

void setup() {
  setupCar();
  WiFi.mode(WIFI_AP);
  WiFi.softAP(WIFI_SSID, WIFI_PASSWORD);
  server.begin();
}

void loop() {
  WiFiClient incoming = server.available();
  if (incoming) {                    // a new phone replaces the old one
    if (client) client.stop();
    client = incoming;
    client.setNoDelay(true);
    stopAll();
  }
  if (client) {
    if (client.connected()) {
      while (client.available()) handleChar(client.read());
    } else {
      client.stop();
      stopAll();                     // the connection dropped
    }
  }
  tickCar();
}
