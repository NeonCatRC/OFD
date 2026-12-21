"""Local route preflight tests. All ADB calls are simulated."""

import contextlib
import io
import json
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

if __package__:
    from . import capture
else:
    import capture


class ReferenceVersionTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.output = Path(tmp.name) / "frames"
        self.log = io.StringIO()
        self.calls = []
        self.version = b"    versionName=0.10[20261105-1241]\r\n"

    def fake_adb(self, cmd, **kwargs):
        command = tuple(cmd[3:])
        self.calls.append(command)
        if command[:3] == ("shell", "dumpsys", "package"):
            if self.version is None:
                raise subprocess.CalledProcessError(1, cmd)
            data = self.version + b"    otherField=private-value\n"
        elif command[:3] == ("shell", "am", "start"):
            data = b"Status: ok"
        elif command[:3] == ("shell", "pm", "path"):
            data = b"package:example.apk"
        else:
            data = {
                ("get-state",): b"device",
                ("shell", "dumpsys", "window"): b"mAwake=true mKeyguardShowing=false",
                ("shell", "wm", "density"): b"Physical density: 420",
                ("shell", "am", "get-config"): b"-notnight-",
                ("shell", "getprop", "ro.build.version.sdk"): b"29",
                ("shell", "getprop", "ro.product.model"): b"test",
                ("exec-out", "screencap", "-p"): b"\x89PNG\r\n\x1a\n\0\0\0\0IEND\xaeB\x60\x82",
            }[command]
        return subprocess.CompletedProcess(cmd, 0, stdout=data, stderr=b"")

    def capture(self, *pages, package=capture.REFERENCE):
        argv = ["capture.py", "--serial", "test", "--wait", "0", *pages]
        if package:
            argv += ["--reference-package", package]
        with patch.object(sys, "argv", argv), patch.object(capture, "OUTPUT", self.output), \
                patch.object(subprocess, "run", self.fake_adb), contextlib.redirect_stdout(self.log), \
                patch.object(capture, "check_window", return_value=("focus", "CompareActivity")):
            capture.main()
        raw = next(self.output.glob("*/metadata.json")).read_text(encoding="utf-8")
        self.assertNotIn("private-value", raw + self.log.getvalue())
        return json.loads(raw)

    def test_old_build_rejects_mixed_batches_before_launch_or_output(self):
        java = Path(__file__).resolve().parents[2] / "playground/src/main/java/ru/neoncatrc/ofd/playground"
        index = (java / "ComparisonIndex.java").read_text(encoding="utf-8")
        shortcuts = re.search(r"\bSHORTCUTS\s*=\s*\{([^}]+)}", index).group(1)
        routes = set(re.findall(r'"(cmp_[a-z0-9_]+)"', shortcuts))
        self.assertEqual(len(routes), 13)
        self.assertEqual(routes, capture.MISSING_NOVEMBER_5)
        for route in routes:
            with self.subTest(route=route), self.assertRaisesRegex(RuntimeError, "lacks requested"):
                self.capture("cmp_button", route)
        self.assertFalse(any(c[:3] == ("shell", "am", "start") for c in self.calls))
        self.assertFalse(self.output.exists())
        self.assertEqual(self.log.getvalue(), "")

    def test_old_build_still_supports_shared_pages(self):
        data = self.capture("cmp_button")
        self.assertEqual(data["reference_version"], "0.10[20261105-1241]")
        self.assertEqual(len(data["frames"]), 2)

    def test_new_build_has_shortcuts(self):
        self.version = b"versionName=0.10[20261129-1438]\n"
        data = self.capture("cmp_tabs")
        self.assertEqual(data["reference_version"], "0.10[20261129-1438]")
        self.assertEqual(data["reference_package"], capture.REFERENCE)

    def test_unknown_or_conflicting_versions_cannot_confirm_shortcuts(self):
        for self.version in (None, b"", b"versionName=null\n", self.version + b"versionName=1\n"):
            with self.assertRaisesRegex(RuntimeError, "Cannot verify"):
                self.capture("cmp_tabs")
        self.assertFalse(self.output.exists())

    def test_other_reference_is_not_subject_to_flyme_restrictions(self):
        self.assertEqual(len(self.capture("cmp_tabs", package="example.demo")["frames"]), 2)

    def test_other_reference_still_works_without_package_dump(self):
        self.version = None
        data = self.capture("cmp_tabs", package="example.demo")
        self.assertIsNone(data["reference_version"])
        self.assertEqual(len(data["frames"]), 2)

    def test_no_reference_does_not_query_package_version(self):
        data = self.capture("cmp_tabs", package=None)
        self.assertNotIn("reference_version", data)
        self.assertFalse(any(c[:3] == ("shell", "dumpsys", "package") for c in self.calls))


if __name__ == "__main__":
    unittest.main()
