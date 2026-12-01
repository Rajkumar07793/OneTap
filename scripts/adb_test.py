#!/usr/bin/env python3
"""Multi-device ADB lab helper for OneTap Accessibility & Restricted Settings QA."""

from __future__ import annotations

import argparse
import os
import shutil
import subprocess
import sys
from pathlib import Path

PACKAGE = "com.example.onetap"
SERVICE_COMPONENT = f"{PACKAGE}/{PACKAGE}.OneTapAccessibilityService"
MAIN_ACTIVITY = f"{PACKAGE}/.MainActivity"
DEFAULT_DEBUG_APK = Path("app/build/outputs/apk/debug/app-debug.apk")


def find_adb() -> str:
    """Locate adb on PATH or in the standard macOS Android SDK directory."""
    on_path = shutil.which("adb")
    if on_path:
        return on_path
    sdk_adb = Path.home() / "Library/Android/sdk/platform-tools/adb"
    if sdk_adb.exists():
        return str(sdk_adb)
    sys.exit("Error: adb not found on PATH or at ~/Library/Android/sdk/platform-tools/adb")


def run_adb(adb: str, args: list[str], serial: str | None = None) -> subprocess.CompletedProcess[str]:
    """Run an adb command, optionally targeting a specific device serial."""
    cmd = [adb]
    if serial:
        cmd.extend(["-s", serial])
    cmd.extend(args)
    return subprocess.run(cmd, text=True, capture_output=True)


def list_online_devices(adb: str) -> list[str]:
    """Return serials of all connected online devices."""
    res = run_adb(adb, ["devices"])
    serials: list[str] = []
    for line in res.stdout.splitlines()[1:]:
        parts = line.strip().split()
        if len(parts) >= 2 and parts[1] == "device":
            serials.append(parts[0])
    return serials


def resolve_targets(adb: str, serial: str | None) -> list[str]:
    devices = list_online_devices(adb)
    if serial:
        if serial not in devices:
            sys.exit(f"Device '{serial}' is not online. Connected: {devices or 'none'}")
        return [serial]
    if not devices:
        sys.exit("No online ADB devices found.")
    return devices


def cmd_status(adb: str, targets: list[str]) -> None:
    for serial in targets:
        model = run_adb(adb, ["shell", "getprop", "ro.product.model"], serial).stdout.strip()
        rel = run_adb(adb, ["shell", "getprop", "ro.build.version.release"], serial).stdout.strip()
        sdk = run_adb(adb, ["shell", "getprop", "ro.build.version.sdk"], serial).stdout.strip()
        installed = bool(
            run_adb(adb, ["shell", "pm", "list", "packages", PACKAGE], serial).stdout.strip()
        )
        enabled_svcs = run_adb(
            adb, ["shell", "settings", "get", "secure", "enabled_accessibility_services"], serial
        ).stdout.strip()
        acc_enabled = run_adb(
            adb, ["shell", "settings", "get", "secure", "accessibility_enabled"], serial
        ).stdout.strip()

        print(f"=== {serial} ({model}, Android {rel} / API {sdk}) ===")
        print(f"  Installed                 : {installed}")
        print(f"  accessibility_enabled     : {acc_enabled}")
        print(f"  enabled_accessibility_svcs: {enabled_svcs}")
        if installed:
            appops = run_adb(adb, ["shell", "appops", "get", PACKAGE], serial).stdout.strip()
            print(f"  appops                    : {appops.replace(os.linesep, ' | ')}")


def cmd_toggle_accessibility(adb: str, targets: list[str], enable: bool) -> None:
    for serial in targets:
        raw = run_adb(
            adb, ["shell", "settings", "get", "secure", "enabled_accessibility_services"], serial
        ).stdout.strip()
        services = [s for s in raw.split(":") if s and s != "null"]

        if enable:
            if SERVICE_COMPONENT not in services:
                services.append(SERVICE_COMPONENT)
            new_val = ":".join(services)
            res = run_adb(adb, ["shell", "settings", "put", "secure", "enabled_accessibility_services", new_val], serial)
            if res.returncode != 0:
                print(f"[{serial}] Failed to enable: {res.stderr.strip() or res.stdout.strip()}")
                continue
            run_adb(adb, ["shell", "settings", "put", "secure", "accessibility_enabled", "1"], serial)
            print(f"[{serial}] Enabled {SERVICE_COMPONENT}")
        else:
            services = [s for s in services if s != SERVICE_COMPONENT]
            if services:
                res = run_adb(adb, ["shell", "settings", "put", "secure", "enabled_accessibility_services", ":".join(services)], serial)
            else:
                res = run_adb(adb, ["shell", "settings", "delete", "secure", "enabled_accessibility_services"], serial)
                if res.returncode == 0:
                    run_adb(adb, ["shell", "settings", "put", "secure", "accessibility_enabled", "0"], serial)
            if res.returncode != 0:
                print(f"[{serial}] Failed to disable: {res.stderr.strip() or res.stdout.strip()}")
                continue
            print(f"[{serial}] Disabled {SERVICE_COMPONENT}")


def cmd_restricted(adb: str, targets: list[str], mode: str) -> None:
    for serial in targets:
        res = run_adb(
            adb, ["shell", "appops", "set", PACKAGE, "ACCESS_RESTRICTED_SETTINGS", mode], serial
        )
        if res.returncode == 0:
            print(f"[{serial}] ACCESS_RESTRICTED_SETTINGS -> {mode}")
        else:
            print(f"[{serial}] Failed: {res.stderr.strip() or res.stdout.strip()}")


def cmd_install(adb: str, targets: list[str], apk_path: Path, clean: bool) -> None:
    if not apk_path.exists():
        sys.exit(f"APK not found at {apk_path}. Build it first with ./gradlew assembleDebug")
    for serial in targets:
        if clean:
            run_adb(adb, ["uninstall", PACKAGE], serial)
        res = run_adb(adb, ["install", "-r", str(apk_path)], serial)
        if res.returncode != 0:
            print(f"[{serial}] Install failed: {res.stderr.strip() or res.stdout.strip()}")
            continue
        run_adb(adb, ["shell", "am", "start", "-n", MAIN_ACTIVITY], serial)
        print(f"[{serial}] Installed {apk_path.name} and launched {MAIN_ACTIVITY}")


def cmd_logs(adb: str, targets: list[str]) -> None:
    for serial in targets:
        print(f"=== Logs: {serial} ===")
        res = run_adb(
            adb,
            ["logcat", "-d", "-s", "OneTapDPM:E", "OneTapDiag:E", "AndroidRuntime:E"],
            serial,
        )
        lines = res.stdout.splitlines()[-30:]
        print("\n".join(lines) if lines else "  (no matching log entries)")


def main() -> None:
    parser = argparse.ArgumentParser(description="OneTap multi-device ADB lab helper")
    parser.add_argument("-s", "--serial", help="Target specific device serial")
    sub = parser.add_subparsers(dest="command", required=True)

    sub.add_parser("status", help="Show device, Accessibility, and AppOps status")
    sub.add_parser("enable", help="Enable OneTapAccessibilityService via Settings.Secure")
    sub.add_parser("disable", help="Disable OneTapAccessibilityService via Settings.Secure")

    rest = sub.add_parser("restricted", help="Set ACCESS_RESTRICTED_SETTINGS appop")
    rest.add_argument("mode", choices=["allow", "ignore", "default"])

    inst = sub.add_parser("install", help="Install APK and launch MainActivity")
    inst.add_argument("--apk", type=Path, default=DEFAULT_DEBUG_APK, help="Path to APK")
    inst.add_argument("--clean", action="store_true", help="Uninstall before installing")

    sub.add_parser("logs", help="Print recent OneTap and crash logs")

    args = parser.parse_args()
    adb = find_adb()
    targets = resolve_targets(adb, args.serial)

    if args.command == "status":
        cmd_status(adb, targets)
    elif args.command == "enable":
        cmd_toggle_accessibility(adb, targets, enable=True)
    elif args.command == "disable":
        cmd_toggle_accessibility(adb, targets, enable=False)
    elif args.command == "restricted":
        cmd_restricted(adb, targets, args.mode)
    elif args.command == "install":
        cmd_install(adb, targets, args.apk, args.clean)
    elif args.command == "logs":
        cmd_logs(adb, targets)


if __name__ == "__main__":
    main()
