# Stike Nyong data protocol

For people writing the firmware on the ESP/Arduino side. The app only **sends**; it never expects a reply.
Ready-made sketches are in `firmware/`.

## Link

| Link | What the app does |
|------|-------------------|
| Wi-Fi | Opens a TCP (or UDP) connection to the IP and port set in the app, then writes bytes. |
| Bluetooth Classic (HC-05, HC-06, ESP32 `BluetoothSerial`) | Serial Port Profile; writes bytes to the serial stream. |
| Bluetooth LE | Writes bytes to a UART-style characteristic. |

## Characters

Every action is **one ASCII character** (visible, `!` to `~`). The user can change any of them in the app,
but no two actions may share a character. Defaults:

| Action | Default | When |
|--------|---------|------|
| Gas | `F` | right control pushed up |
| Brake | `B` | right control pushed down |
| Throttle neutral | `S` | right control released / centred |
| Left | `L` | left control pushed left |
| Right | `R` | left control pushed right |
| Steering neutral | `C` | left control released / centred |
| Button 1, 2, 3 | `1`, `2`, `3` | custom buttons, pressed |

Throttle and steering are independent: a car can send `F` and `L` at the same time.
Buttons send their character when pressed; releasing a button sends nothing.

## Framing

By default characters are sent **without any separator** (one raw byte each).
The user may choose a terminator appended after every character: none (default), `\n`, or `\r\n`.

## Send modes

- **On press** (default): a character is sent only when something changes. Letting go of a control sends its
  neutral character (`S` or `C`). A held control is **not** repeated.
- **Stream**: every interval (default 50 ms, user-adjustable 20 to 500 ms) the app sends the current state:
  the throttle character, the steering character, and the character of each held button. Neutral characters
  are sent too, so a quiet link means the app is gone.

## Safety (recommended for firmware authors)

The app sends both neutral characters (`S`, `C`) when the user releases a control, disconnects,
or leaves the app. It cannot guarantee delivery on a dead link, so your firmware should stop the motors when:
- in Stream mode, no character arrives for about 500 ms, and
- the connection drops.

## Wi-Fi notes

- The phone must already be joined to the ESP's Wi-Fi (or the same router) before tapping Connect.
- When the Wi-Fi network has no internet (typical for an ESP access point), the app still sends over that
  Wi-Fi network instead of mobile data.
- TCP: the ESP is the server; the app connects, writes bytes, and never reads. UDP: one datagram per write.
- There is no automatic reconnect. After a failure the app shows "Connection failed"; the user taps Connect again.
- Test without hardware: `python docs/tools/receiver.py` (TCP) or `python docs/tools/receiver.py --udp` on a
  computer on the same Wi-Fi, then use that computer's IP in the app.

## Bluetooth notes

- Bluetooth Classic only (Serial Port Profile, UUID `00001101-0000-1000-8000-00805F9B34FB`): HC-05, HC-06,
  or an original ESP32 using `BluetoothSerial`. ESP32-S3/C3/C6 have no Bluetooth Classic (BLE only), and BLE is not supported yet.
- The device must be paired first in the phone's Bluetooth settings (HC-05/HC-06 PIN is usually `1234` or `0000`).
- Same bytes as Wi-Fi: the app only writes. Android 12+ asks for the "Nearby devices" permission the first time.
