#!/usr/bin/env python3
"""Pretend to be the car: print every character Stike Nyong sends.

Usage:
  python receiver.py                 # TCP on port 8888
  python receiver.py --udp           # UDP on port 8888
  python receiver.py --port 9000

Put the phone and this computer on the same Wi-Fi, then enter this computer's IP
(printed below) and the same port in the app. Allow Python through the firewall if asked.
"""
import argparse
import datetime
import socket


def stamp():
    return datetime.datetime.now().strftime("%H:%M:%S.%f")[:-3]


def show(data):
    return data.decode("ascii", "replace").replace("\r", "\\r").replace("\n", "\\n")


def local_ip():
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.connect(("10.255.255.255", 1))
            return s.getsockname()[0]
    except OSError:
        return "unknown"


def run_tcp(port):
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as server:
        server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        server.bind(("", port))
        server.listen(1)
        while True:
            client, addr = server.accept()
            print(f"[{stamp()}] connected from {addr[0]}")
            with client:
                while True:
                    data = client.recv(1024)
                    if not data:
                        break
                    print(f"[{stamp()}] {show(data)}")
            print(f"[{stamp()}] disconnected")


def run_udp(port):
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as server:
        server.bind(("", port))
        while True:
            data, addr = server.recvfrom(1024)
            print(f"[{stamp()}] {addr[0]}: {show(data)}")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--port", type=int, default=8888)
    parser.add_argument("--udp", action="store_true")
    args = parser.parse_args()
    kind = "UDP" if args.udp else "TCP"
    print(f"Listening on {kind} {local_ip()}:{args.port}  (Ctrl+C to stop)")
    try:
        (run_udp if args.udp else run_tcp)(args.port)
    except KeyboardInterrupt:
        print()


if __name__ == "__main__":
    main()
