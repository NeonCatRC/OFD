"""Capture installed Playground screens on an unlocked, dedicated test device (Python 3.9+)."""

import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import time


OFD = "ru.neoncatrc.ofd.playground"
OUTPUT = Path(__file__).resolve().parents[2] / "build" / "frames"
REFERENCE = "ru.neoncatrc.flymeplayground"
OFD_ONLY = {"compare", "cmp_fast_scroll", "cmp_fast_scroll_handle", "cmp_popup",
            "cmp_flymece_plan", "cmp_slider", "cmp_slider_prefs"}
# The November 5 APK opens CompareActivity even for these unsupported routes.
NOVEMBER_5 = "0.10[20261105-1241]"
MISSING_NOVEMBER_5 = {
    "cmp_search", "cmp_search_filled", "cmp_notice", "cmp_notice_top", "cmp_notice_bottom",
    "cmp_notice_action", "cmp_tabs", "cmp_tabs_large", "cmp_tabs_large_collapsed",
    "cmp_bar_modes", "cmp_bigbar_modes", "cmp_list_selection", "cmp_list_sections",
}


def version_name(dump):
    """Keep only one unambiguous version label. Never store or log package dumps."""
    names = {value.strip() for value in re.findall(r"(?m)^[ \t]*versionName[ \t]*=([^\r\n]*)", dump)}
    if len(names) == 1:
        value = names.pop()
        if value != "null" and re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9._+\[\]-]{0,127}", value):
            return value
    return None


def arguments():
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    parser.add_argument("--serial", required=True, help="ADB device serial")
    parser.add_argument("--reference-package", help="optional Playground with the same MainActivity routes")
    parser.add_argument("--ofd-package-suffix", metavar="SUFFIX",
                        help="application ID suffix of a parallel OFD build, e.g. qa16")
    parser.add_argument("--cold-start", action="store_true",
                        help="force-stop each target Playground before opening each route (discards unsaved state)")
    parser.add_argument("--wait", type=float, default=1.5, help="seconds after each launch (default 1.5)")
    parser.add_argument("pages", nargs="+", metavar="page", help="home, a catalogue ID, compare or cmp_*")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-zA-Z0-9][a-zA-Z0-9.:_-]{0,127}", args.serial):
        parser.error("invalid ADB serial")
    suffix = args.ofd_package_suffix
    if suffix is not None and not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]*", suffix):
        parser.error("expected a single Android package suffix, e.g. qa16")
    args.ofd_package = OFD if suffix is None else f"{OFD}.{suffix}"
    package = args.reference_package
    if package is not None and (package == args.ofd_package or not re.fullmatch(
            r"[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+", package)):
        parser.error("expected a separate Android reference package")
    if not 0 <= args.wait <= 120:
        parser.error("--wait must be between 0 and 120 seconds")
    activity = Path(__file__).resolve().parents[2] / "playground/src/main/java/ru/neoncatrc/ofd/playground/MainActivity.java"
    catalogue = activity.with_name("PlaygroundCatalog.java")
    demos = {"home", "compare"}
    if catalogue.is_file():
        demos.update(re.findall(r'new Entry\("([a-z]+)"', catalogue.read_text(encoding="utf-8")))
    if len(set(args.pages)) != len(args.pages) or not all(
            page in demos or re.fullmatch(r"cmp_[a-z][a-z0-9]*(?:_[a-z0-9]+)*", page) for page in args.pages):
        parser.error("expected distinct Playground route names")
    if package == REFERENCE and OFD_ONLY.intersection(args.pages):
        parser.error("OFD-only route: omit --reference-package for this page")
    if activity.is_file():
        pages = re.search(r"\bPAGES\s*=\s*\{([^}]+)}", activity.read_text(encoding="utf-8"))
        if pages and set(args.pages) - demos - set(re.findall(r'"(cmp_[a-z0-9_]+)"', pages.group(1))):
            parser.error("unknown route in the OFD Playground catalogue")
    return args


def unlocked(state):
    flags = re.findall(r"\b(?:isKeyguardShowing|mKeyguardShowing|mShowingLockscreen)=(true|false)\b", state)
    # Android 10 reports the keyguard in its own policy block.
    flags += re.findall(r"(?m)^[ \t]*KeyguardServiceDelegate:?[ \t]*(?:\r?\n[ \t]+)?showing=(true|false)\b",
                        state)
    awake = re.findall(r"\bmAwake=(true|false)\b", state)
    if (not flags or "true" in flags or not awake or "false" in awake
            or re.search(r"\bmScreenOnFully=false\b", state)):
        raise RuntimeError("Device locked, asleep or keyguard status unavailable.")


def check_window(state, package, namespace, page=None):
    unlocked(state)
    focus = re.findall(r"(?m)^\s*mCurrentFocus=(Window\{[^\n}]+\})", state)
    # Android 10 repeats the same record inside AppWindowToken and Token wrappers.
    # The activity token, user and task must agree, not just the package name.
    apps = set()
    for line in re.findall(r"(?m)^[ \t]*mFocusedApp=([^\r\n]*)", state):
        records = re.findall(r"\bActivityRecord\{[^{}]*\}", line)
        if len(records) > 1:
            raise RuntimeError("Ambiguous foreground activity.")
        apps.add(records[0] if records else line.strip())
    prefix = re.escape(namespace) if namespace != package else rf"(?:{re.escape(namespace)})?"
    activity = "MainActivity" if namespace == OFD else "(?:MainActivity|CompareActivity)"
    if package == REFERENCE and page is not None:
        # A missing catalogue route leaves the launcher in focus. Reject it as a false comparison.
        activity = "CompareActivity" if page.startswith("cmp_") else {
            "home": "MainActivity", "list": "ListDemoActivity", "bars": "BarsActivity",
            "diag": "DiagActivity", "all": "AllViewsActivity",
        }.get(page, "PageActivity")
    component = rf"(?<![\w.]){re.escape(package)}/{prefix}\.({activity})(?=[\s}}]|$)"
    active = next(iter(apps)) if len(apps) == 1 else ""
    app = re.search(component, active)
    target = re.search(component, focus[0]) if len(focus) == 1 else None
    popup = len(focus) == 1 and re.search(r"\sPopupWindow(?::[\w.-]+)?\}", focus[0])
    if not app or not (popup or (target and target[1] == app[1])):
        raise RuntimeError("Expected Playground activity is not in focus.")
    # Reject split screen, keyboards and overlays. Never print or retain a window dump.
    found = False
    for window in re.split(r"(?m)^\s*Window #\d+ ", state)[1:]:
        if not re.search(r"\b(?:isOnScreen|isVisible)=true\b", window):
            continue
        owner = re.search(r"\bpackage=([\w.]+)", window)
        name = owner.group(1) if owner else None
        head = window.splitlines()[0]
        if name in ("android", "com.android.systemui") and re.search(
                r"\b(?:StatusBar|NavigationBar\d*|ScreenDecor(?:Hwc)?Overlay\w*)\}", head):
            continue
        # Windows are listed front to back. Only the focused test window may be on top.
        if name == package and (found or head.startswith(focus[0])):
            found = True
            continue
        if found and (re.search(r"\bty=WALLPAPER\b", window)
                      or (name == "com.meizu.flyme.sdkstage.wallpaper.cosmic"
                          and re.search(r"\.CosmicWallpaper\}:?\s*$", head))):
            continue
        raise RuntimeError("Another window is visible. Dismiss overlays or the keyboard during --wait.")
    if not found:
        raise RuntimeError("Cannot verify ownership of the visible window on this device.")
    return focus[0], active


def main():
    args = arguments()
    targets = {"ofd": args.ofd_package}
    if args.reference_package:
        targets = {"reference": args.reference_package, **targets}

    def adb(*command):
        try:
            result = subprocess.run(["adb", "-s", args.serial, *command], check=True,
                                    capture_output=True, timeout=30)
        except (OSError, subprocess.SubprocessError) as error:
            raise RuntimeError("ADB failed. Check platform-tools and the selected device's authorization.") from error
        if b"not started" in result.stderr.lower():
            raise RuntimeError("Existing activity reused. Frame discarded.")
        return result.stdout

    def shell(*command):
        return adb("shell", *command).decode("utf-8", "replace").strip()

    if adb("get-state").strip() != b"device":
        raise RuntimeError("Selected device is not ready.")
    unlocked(shell("dumpsys", "window"))
    for label, package in targets.items():
        if not shell("pm", "path", package).startswith("package:"):
            raise RuntimeError(f"Missing {label} application.")
    if args.reference_package:
        try:
            version = version_name(shell("dumpsys", "package", args.reference_package))
        except RuntimeError:
            # Other reference packages can still be compared without version information.
            version = None
        affected = MISSING_NOVEMBER_5.intersection(args.pages)
        if args.reference_package == REFERENCE and affected:
            if version is None:
                raise RuntimeError("Cannot verify Flyme Playground version for the requested routes.")
            if version == NOVEMBER_5:
                raise RuntimeError(f"This Flyme Playground build lacks requested screens ({', '.join(sorted(affected))}). "
                                   "Use a newer reference or omit --reference-package.")
    density = re.findall(r"(?:Physical|Override) density:\s*(\d+)", shell("wm", "density"))
    theme = re.search(r"-(notnight|night)\b", shell("am", "get-config"))
    api = shell("getprop", "ro.build.version.sdk")
    if not density or not api.isdigit():
        raise RuntimeError("Cannot determine API level or display density.")
    started = datetime.now(timezone.utc)
    metadata = {
        "started_utc": started.isoformat(),
        "model": shell("getprop", "ro.product.model"),
        "api": int(api),
        "density_dpi": int(density[-1]),
        "system_theme": theme.group(1) if theme else "unknown",
        "wait_seconds": args.wait,
        "frames": [],
    }
    if args.reference_package:
        metadata.update(reference_package=args.reference_package, reference_version=version)
    OUTPUT.mkdir(parents=True, exist_ok=True)
    run = Path(tempfile.mkdtemp(prefix=started.strftime("%Y%m%d-%H%M%SZ-"), dir=OUTPUT))
    print(f"Output: build/frames/{run.name}", flush=True)
    for label in targets:
        (run / label).mkdir()
    for page in args.pages:
        for label, package in targets.items():
            print(f"{label} {page}", flush=True)
            unlocked(shell("dumpsys", "window"))
            namespace = OFD if label == "ofd" else package
            activity = ".MainActivity" if namespace == package else f"{namespace}.MainActivity"
            flags = ("-W", "-S") if args.cold_start else ("-W",)
            result = shell("am", "start", *flags, "-n", f"{package}/{activity}", "--es", "open", page)
            if not re.search(r"(?m)^Status:\s*ok\s*$", result) or "not started" in result.lower():
                raise RuntimeError("Could not verify a fresh screen launch.")
            time.sleep(args.wait)
            before = check_window(shell("dumpsys", "window"), package, namespace, page)
            captured = datetime.now(timezone.utc)
            png = adb("exec-out", "screencap", "-p")
            if check_window(shell("dumpsys", "window"), package, namespace, page) != before:
                raise RuntimeError("Focus changed during capture. Frame discarded.")
            if not png.startswith(b"\x89PNG\r\n\x1a\n") or not png.endswith(b"\0\0\0\0IEND\xaeB\x60\x82"):
                raise RuntimeError("Incomplete PNG from screencap.")
            relative = f"{label}/{page}.png"
            (run / relative).write_bytes(png)
            metadata["frames"].append({"file": relative, "captured_utc": captured.isoformat()})
            (run / "metadata.json").write_text(json.dumps(metadata, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    try:
        main()
    except (RuntimeError, OSError) as exc:
        print(f"Capture stopped. {exc}", file=sys.stderr)
        sys.exit(1)
