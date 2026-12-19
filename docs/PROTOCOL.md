# Stike Nyong data protocol

For people writing the firmware on the ESP/Arduino side. The app only **sends**; it never expects a reply.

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
