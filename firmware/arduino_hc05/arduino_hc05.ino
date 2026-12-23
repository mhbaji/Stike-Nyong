// Stike Nyong example firmware: Arduino Uno / Nano + HC-05 or HC-06 over Bluetooth Classic.
// Pair the module in the phone's Bluetooth settings first (PIN usually 1234 or 0000), then in the app
// choose Bluetooth, pick the module, and tap Connect.
//
// HC-05/HC-06 wiring: module TX -> Arduino pin 10, module RX -> Arduino pin 11 through a voltage
// divider (1 kOhm from pin 11 to RX, 2 kOhm from RX to GND), VCC 5 V, GND to GND.
// The module's default speed is 9600 baud (HC-05 in AT mode: 38400).
//
// Protocol: see docs/PROTOCOL.md.
// Wiring (two L298N channels or two small H-bridges):
//   Drive motor (rear wheels)    -> channel A: IN1, IN2, ENA
//   Steering motor (front wheels) -> channel B: IN3, IN4, ENB
//   Lights: LED + resistor.  Horn: active buzzer.
// Button 1 = lights on/off, button 2 = horn, button 3 = slow/full speed.

#include <SoftwareSerial.h>

const long BAUD = 9600;
SoftwareSerial bt(10, 11);   // RX, TX

const int PIN_DRIVE_IN1 = 7;
const int PIN_DRIVE_IN2 = 8;
const int PIN_DRIVE_EN = 5;    // PWM pin
const int PIN_STEER_IN1 = 2;
const int PIN_STEER_IN2 = 4;
const int PIN_STEER_EN = 6;    // PWM pin
const int PIN_LIGHT = A0;
const int PIN_HORN = A1;
const int LIGHT_ON = HIGH;
const int LIGHT_OFF = LOW;

void setupPwm() {}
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

// A bare serial module does not tell the Arduino when the phone leaves, so use the timeout
// (STREAM_TIMEOUT_MS above) together with Stream mode if you want the car to stop on its own.

void setup() {
  setupCar();
  bt.begin(BAUD);
}

void loop() {
  while (bt.available()) handleChar(bt.read());
  tickCar();
}
