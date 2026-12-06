import os
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import windows_game_test as launcher


class PrivateGameTests(unittest.TestCase):
    def test_reject_fullscreen_before_launch(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            instance = root / "test instance"
            instance.mkdir()
            options = instance / "options.txt"
            options.write_text("fullscreen:true\n", encoding="utf8")
            args = root / "java.args"
            args.write_text('--gameDir="test instance"\n', encoding="utf8")
            with self.assertRaises(ValueError):
                launcher.require_windowed(["java", "@java.args"], root)
            self.assertEqual(options.read_text(), "fullscreen:true\n")
            options.write_text("fullscreen:false\nkey_key.fullscreen:key.keyboard.f11\n", encoding="utf8")
            launcher.require_windowed(["java", "@java.args"], root)
            with self.assertRaises(ValueError):
                launcher.require_windowed(["java", "--fullscreen"], root)
            args.write_text('"--fullscreen"\n', encoding="utf8")
            with self.assertRaises(ValueError):
                launcher.require_windowed(["java", "@java.args"], root)

    @unittest.skipUnless(os.name == "nt", "Windows desktops")
    def test_private_process_reports_desktop_and_exit_code(self):
        try:
            import win32service
        except ImportError:
            self.skipTest("Requires pywin32")
        # Query the child thread's desktop without creating a window or switching desktops.
        probe = """
import ctypes as c
import win32api, win32service
name = c.create_unicode_buffer(256)
desktop = win32service.GetThreadDesktop(win32api.GetCurrentThreadId())
assert c.windll.user32.GetUserObjectInformationW(c.c_void_p(int(desktop)), 2, name, c.sizeof(name), None)
print(name.value)
raise SystemExit(13)
"""
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "probe.log"
            with path.open("w") as log:
                self.assertEqual(launcher.run([sys.executable, "-c", probe], directory, log), 13)
            self.assertTrue(path.read_text().strip().startswith("JugcraftTest_"))


if __name__ == "__main__":
    unittest.main()
