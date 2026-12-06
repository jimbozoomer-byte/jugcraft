"""Run a local Windows game test on a separate, noninteractive desktop.

Requires pywin32. Run in the isolated test directory with the normal test
command after the log path. Never switches the user's desktop or changes
the player's game options. If setup fails there is no visible fallback.
"""
from pathlib import Path
import os
import shlex
import subprocess
import sys
import uuid


def require_windowed(command, cwd):
    """Reject fullscreen requests without rewriting any game instance's settings."""
    cwd = Path(cwd)
    args = []
    for arg in map(str, command[1:]):
        if arg.startswith("@") and not arg.startswith("@@"):
            # The local Fabric runner uses quoted Java argument files with Windows paths.
            raw = (cwd / arg[1:]).read_text(encoding="utf-8-sig")
            tokens = shlex.shlex(raw, posix=True)
            tokens.escape = ""
            tokens.whitespace_split = True
            args.extend(tokens)
        else:
            args.append(arg)
    instance = cwd
    for index, arg in enumerate(args):
        flag, sep, value = arg.partition("=")
        if flag.lower() == "--fullscreen":
            raise ValueError("Remove --fullscreen from the isolated test arguments.")
        if flag.lower() == "--gamedir":
            instance = cwd / (value if sep else args[index + 1])
    settings = instance / "options.txt"
    if settings.is_file():
        for line in settings.read_text(encoding="utf-8-sig").splitlines():
            key, _, value = line.partition(":")
            if key.strip().lower() == "fullscreen" and value.strip().lower() != "false":
                raise ValueError(f"Set fullscreen:false in the isolated test options at {settings}.")


def run(command, cwd, log):
    require_windowed(command, cwd)
    import msvcrt
    import win32con
    import win32event
    import win32process
    import win32service

    name = "JugcraftTest_" + uuid.uuid4().hex
    desktop = win32service.CreateDesktop(name, 0, win32con.GENERIC_ALL, None)
    try:
        startup = win32process.STARTUPINFO()
        startup.lpDesktop = name
        startup.dwFlags = win32con.STARTF_USESTDHANDLES
        with open(os.devnull, "rb") as source:
            stdin = msvcrt.get_osfhandle(source.fileno())
            stdout = msvcrt.get_osfhandle(log.fileno())
            startup.hStdInput = stdin
            startup.hStdOutput = startup.hStdError = stdout
            previous = os.get_handle_inheritable(stdout)
            try:
                os.set_handle_inheritable(stdin, True)
                os.set_handle_inheritable(stdout, True)
                process, thread, pid, _ = win32process.CreateProcess(
                    None, subprocess.list2cmdline(command), None, None, True,
                    subprocess.CREATE_NO_WINDOW, None, str(cwd), startup)
            finally:
                os.set_handle_inheritable(stdout, previous)
        thread.Close()
        print(f"Test PID {pid} on {name}", flush=True)
        try:
            win32event.WaitForSingleObject(process, win32event.INFINITE)
            return win32process.GetExitCodeProcess(process)
        finally:
            process.Close()
    finally:
        desktop.CloseDesktop()


if __name__ == "__main__":
    if len(sys.argv) < 3 or os.name != "nt":
        raise SystemExit("On Windows use python windows_game_test.py TEST_LOG COMMAND [ARG ...]")
    with Path(sys.argv[1]).open("w") as log:
        sys.exit(run(sys.argv[2:], Path.cwd(), log))
