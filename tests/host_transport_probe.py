"""Prove the host session on the disposable hosted emulator, then write a small receipt."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import threading
import time

from host_transport import API, SERIAL, Operation, Refused, Session, platform_tools, require


def refused(reason, action):
    """Run an action that must be refused for exactly this reason."""
    try:
        action()
    except Refused as refusal:
        require(refusal.reason == reason, f"expected {reason}, got {refusal.reason}")
        return True
    raise Refused(f"expected {reason}, but it was allowed")


def after(seconds, action):
    timer = threading.Timer(seconds, action)
    timer.daemon = True
    timer.start()


def reopen(run, limit=60):
    """Open a new session once the emulator is back."""
    deadline = time.monotonic() + limit
    while True:
        try:
            return Session(run)
        except Refused:
            if time.monotonic() >= deadline:
                raise
            time.sleep(1)


def acceptance(run):
    results = {}
    session = Session(run)
    results["typed_read_only_operations"] = all(
        session.perform(operation) is not None for operation in Operation if operation is not Operation.WAIT)
    results["free_form_command_refused"] = refused("unknown-operation", lambda: session.perform("shell id"))

    cancel = threading.Event()
    after(0.5, cancel.set)
    results["cancelled"] = refused("cancelled", lambda: session.perform(Operation.WAIT, cancel))
    results["usable_after_cancel"] = session.perform(Operation.API_LEVEL) == API

    results["timed_out"] = refused("timeout", lambda: session.perform(Operation.WAIT))
    results["closed_after_timeout"] = refused("session-closed", lambda: session.perform(Operation.API_LEVEL))

    revoked = Session(run)
    after(0.5, revoked.revoke)
    results["revoked_while_running"] = refused("revoked", lambda: revoked.perform(Operation.WAIT))
    results["closed_after_revoke"] = refused("session-closed", lambda: revoked.perform(Operation.API_LEVEL))

    expired = Session(run, lifetime=30)
    expired._ends = time.monotonic()
    results["expired"] = refused("expired", lambda: expired.perform(Operation.API_LEVEL))

    dropped = Session(run)
    after(0.5, lambda: run(("-s", SERIAL, "reconnect"), 10))
    results["disconnected_while_running"] = refused("transport-failed", lambda: dropped.perform(Operation.WAIT))
    again = reopen(run)
    results["closed_after_disconnect"] = refused("session-closed", lambda: dropped.perform(Operation.API_LEVEL))
    results["new_session_after_disconnect"] = again.perform(Operation.API_LEVEL) == API
    return results


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk", required=True, type=Path)
    parser.add_argument("--receipt", required=True, type=Path)
    args = parser.parse_args()
    require(os.environ.get("GITHUB_ACTIONS") == "true" and os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted",
            "this check runs only on a disposable GitHub-hosted runner")
    tools = Path(os.environ["ANDROID_HOME"]).resolve(strict=True) / "platform-tools"
    adb = (tools / "adb").resolve(strict=True)
    require(adb.parent == tools and os.access(adb, os.X_OK), "unexpected platform tools")
    require(args.apk.name == "app-debug.apk" and args.apk.is_file(), "expected the verified debug APK")
    run = platform_tools(adb)
    version = re.search(r"^Version ([0-9.]+-[0-9]+)$", run(("version",), 10), re.MULTILINE)
    require(version is not None, "platform tools version unavailable")
    results = acceptance(run)
    require(all(value is True for value in results.values()), "a check did not pass")
    with args.apk.open("rb") as apk:
        digest = hashlib.file_digest(apk, "sha256").hexdigest()
    receipt = {
        "schema": "android-access-host-transport/2",
        "scope": "disposable hosted emulator, read-only",
        "platform_tools": version.group(1),
        "apk_sha256": digest,
        "app_activation_performed": False,
        "results": results,
    }
    args.receipt.parent.mkdir(parents=True, exist_ok=True)
    with args.receipt.open("x", encoding="utf-8") as output:
        json.dump(receipt, output, indent=2)
        output.write("\n")
    print(json.dumps(receipt, indent=2), flush=True)
    print("PASS host transport", flush=True)


if __name__ == "__main__":
    main()
