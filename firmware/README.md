# Example firmware

Four ready-to-flash Arduino sketches for a toy car with two motors: one **drive** motor (gas and brake) and one
**steering** motor, each on an H-bridge such as an L298N. They follow `docs/PROTOCOL.md` and use the app's default
characters. If you change a character in the app, change the same constant at the top of the sketch.

| Folder | Board | Link | App setting |
|--------|-------|------|-------------|
| `esp32_wifi` | ESP32 | Wi-Fi access point, TCP (or UDP) | Wi-Fi, `192.168.4.1`, port `8888` |
| `esp32_bluetooth` | ESP32 (original, not S3/C3/C6) | Bluetooth Classic | Bluetooth, device `StikeNyong-Car` |
| `esp8266_wifi` | NodeMCU / Wemos D1 mini | Wi-Fi access point, TCP | Wi-Fi, `192.168.4.1`, port `8888` |
| `arduino_hc05` | Arduino Uno / Nano + HC-05 or HC-06 | Bluetooth Classic | Bluetooth, pick the module |

## What the buttons do

| Button | Action |
|--------|--------|
| 1 | Lights on / off |
| 2 | Horn (a short beep) |
| 3 | Slow / full speed |

The app sends a button's character only when it is pressed, and repeats it in Stream mode. The sketches count
repeats closer than 400 ms as one press, so a held button does not flicker.

## Safety

- The car stops when the connection drops (TCP and ESP32 Bluetooth). A plain HC-05/HC-06 cannot tell the Arduino
  when the phone leaves.
- In the app's **Stream** mode, set `STREAM_TIMEOUT_MS = 500` at the top of the sketch so the car also stops when
  data stops. Leave it at `0` in the default **On press** mode, because a held control is not repeated there and
  the car would stop while you hold Gas.
- UDP has no connection at all, so UDP needs Stream mode and `STREAM_TIMEOUT_MS = 500`.
- Test with the wheels off the ground first. Power the motors from their own battery, not from the board's USB,
  and join all grounds.

## Try it

1. Open the sketch folder in the Arduino IDE (install the ESP32 or ESP8266 board package if needed) and upload.
2. Wi-Fi sketches: join the network `StikeNyong-Car` (password `12345678`; change it in the sketch).
   Bluetooth sketches: pair the device in the phone's Bluetooth settings.
3. In the app: Settings, Edit, choose the connection as in the table, Save, then Connect.

## Status

The sketches were written without a board or the board packages in hand. The shared logic (characters, buttons,
timeout) was tested on a computer with stand-ins for the Arduino functions; the board-specific parts (Wi-Fi,
Bluetooth, PWM) have not been compiled. If the Arduino IDE shows an error, send it over.
