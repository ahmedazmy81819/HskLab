#!/usr/bin/env python3
"""Reconnect to the phone over wireless adb without USB.

Wireless debugging picks a new random port every time it restarts, and DHCP
can change the IP too. This script scans for the adb port and reconnects.

Usage:
    ./connect-device.py                # last known IP, then LAN neighbours
    ./connect-device.py 192.168.1.127   # try one IP first
    ./connect-device.py --install      # connect, then ./gradlew installDebug
"""
import os
import socket
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor

PORT_RANGE = range(30000, 50001)
STATE_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".device-ip")


def adb(*args):
    return subprocess.run(["adb", *args], capture_output=True, text=True, stderr=subprocess.STDOUT).stdout


def online_device():
    for line in adb("devices").splitlines()[1:]:
        if line.strip().endswith("\tdevice"):
            return line.split()[0]
    return None


def local_subnet():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
    finally:
        s.close()
    return ip.rsplit(".", 1)[0] + "."


def neighbors():
    """IPs the machine has seen recently on the LAN (ARP table)."""
    out = subprocess.run(["ip", "neigh"], capture_output=True, text=True).stdout
    ips = []
    for line in out.splitlines():
        parts = line.split()
        if parts and parts[0].count(".") == 3 and not parts[0].endswith(".255"):
            ips.append(parts[0])
    return ips


def candidate_ips(explicit):
    if explicit:
        return [explicit]
    ips = []
    if os.path.exists(STATE_FILE):
        ips.append(open(STATE_FILE).read().strip())
    subnet = local_subnet()
    ips += [ip for ip in neighbors() if ip.startswith(subnet)]
    seen = set()
    return [ip for ip in ips if ip and not (ip in seen or seen.add(ip))]


def open_ports(ip, limit=4):
    found = []

    def probe(port):
        s = socket.socket()
        s.settimeout(0.15)
        try:
            return port if s.connect_ex((ip, port)) == 0 else None
        finally:
            s.close()

    with ThreadPoolExecutor(max_workers=400) as ex:
        for port in ex.map(probe, PORT_RANGE, chunksize=50):
            if port:
                found.append(port)
                if len(found) >= limit:
                    return found
    return found


def try_connect(ip):
    ports = open_ports(ip)
    if not ports:
        return False
    print(f"{ip}: candidate adb port(s) {ports}")
    for port in ports:
        adb("disconnect", f"{ip}:{port}")
        out = adb("connect", f"{ip}:{port}").strip()
        print(f"  adb connect {ip}:{port} -> {out}")
        if "connected to" in out and online_device():
            return True
    return False


def drop_stale():
    """Remove offline/unauthorized entries so adb never sees two 'devices'."""
    for line in adb("devices").splitlines()[1:]:
        parts = line.split()
        if len(parts) >= 2 and parts[1] != "device":
            adb("disconnect", parts[0])
            print(f"dropped stale {parts[0]} ({parts[1]})")


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    install = "--install" in sys.argv
    drop_stale()

    if not online_device():
        for ip in candidate_ips(args[0] if args else None):
            if try_connect(ip):
                with open(STATE_FILE, "w") as f:
                    f.write(ip)
                break
            time.sleep(0.2)

    device = online_device()
    if not device:
        print("No wireless adb device found. Is Wireless debugging on and the phone on this Wi-Fi?")
        return 1
    print(f"Connected: {device}")

    if install:
        return subprocess.run(["./gradlew", "installDebug"], cwd=os.path.dirname(os.path.abspath(__file__))).returncode
    return 0


if __name__ == "__main__":
    sys.exit(main())
