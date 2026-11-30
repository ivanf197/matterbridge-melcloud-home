"""Exact per-stage keys and build commands for ephemeral GitHub runners."""
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys

root = Path(__file__).resolve().parents[1]
os.chdir(root)
recipes = re.split(r"\n\s*\n", Path("Makefile").read_text())
# Each cache covers a disjoint group of build outputs. No signing material is cached.
stages = {
    "runtime": (["$(NODE)", "$(STL)", "$(CACHE)/$(MOBILE)", "build/licenses/node.txt", "build/licenses/mobile.txt", "build/licenses/ndk.txt"],
                ["build-support/fetch.py"], ["build/native/libnode.so", "build/native/libc++_shared.so", "build/licenses/node.txt", "build/licenses/mobile.txt", "build/licenses/ndk.txt"]),
    "runner": (["$(HOST)"], ["native/main.cpp"], ["build/native/libbridge_runner.so"]),
    "deps": (["build/npm/.ready", "build/assets/bundle.zip"], ["runtime/package.json", "runtime/package-lock.json"], ["build/assets/bundle.zip"]),
    "dex": (["build/dex/classes.dex"], sorted(str(p) for p in Path("src").rglob("*.java")), ["build/dex/classes.dex"]),
}
def sha(path):
    with Path(path).open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()

def make_key(stage):
    targets, paths, _ = stages[stage]
    sdk = "sdk37-bt37.0.0"
    ndk = "ndk28.2.13676358-arm64-api31"
    tools = {"runtime": ndk, "runner": ndk, "deps": "node24.22.3-npm11-linux-x64", "dex": sdk + "-jdk21"}
    data = [stage, tools[stage], os.environ.get("RUNNER_OS", "Linux")]
    if stage == "deps":
        data.extend(subprocess.check_output([tool, "--version"], text=True).strip() for tool in ("node", "npm"))
    if stage == "dex":
        data.append(subprocess.check_output(["java", "-version"], stderr=subprocess.STDOUT, text=True))
    for target in targets:
        data.append(next(r for r in recipes if r.startswith(target + ":")))
    if stage == "deps": data.append(Path("build-support/archive.py").read_text().split('elif sys.argv')[0])
    if stage in ("runtime", "runner"):
        data.extend(line for line in recipes[0].splitlines() if line.startswith(("MOBILE ", "MOBILE_SHA ", "NDK ", "LLVM ", "NODE ", "STL ", "HOST ")))
    if stage == "dex":
        data.extend(line for line in recipes[0].splitlines() if line.startswith(("JAVAC ", "PLATFORM ", "BT ", "JAVA_SOURCES ")))
    data.extend((path, sha(path)) for path in paths)
    if stage == "runner": data.append(make_key("runtime"))
    return hashlib.sha256(json.dumps(data).encode()).hexdigest()

def receipt(stage): return Path("build/receipts") / (stage + ".json")
def verify(stage):
    files = stages[stage][2]
    record = json.loads(receipt(stage).read_text())
    if record != {"key": make_key(stage), "files": {p: sha(p) for p in files}}:
        raise RuntimeError("Cache verification failed: " + stage)

def install_component(component):
    sdk_root = Path(os.environ["ANDROID_HOME"])
    latest = sdk_root / "cmdline-tools/latest/bin/sdkmanager"
    candidates = [latest, *sorted(sdk_root.glob("cmdline-tools/*/bin/sdkmanager"), reverse=True)]
    executable = next((str(p) for p in candidates if p.is_file()), shutil.which("sdkmanager"))
    if not executable:
        raise FileNotFoundError(f"No SDK command-line tools under {sdk_root}")
    subprocess.run([executable, f"--sdk_root={sdk_root}", component], check=True)

def sdk_component(component, folder):
    if not (Path(os.environ["ANDROID_HOME"]) / folder).is_dir():
        install_component(component)

def sdk():
    sdk_component("build-tools;37.0.0", "build-tools/37.0.0")
    if not any((Path(os.environ["ANDROID_HOME"]) / "platforms" / n / "android.jar").exists() for n in ["android-37", "android-37.0"]):
        install_component("platforms;android-37.0")

def make(targets, supplied=()):
    args = ["make", "-j2"]
    for name in supplied: args += ["-o", name]
    subprocess.run(args + list(targets), check=True)

def build(stage):
    if stage in ("runtime", "runner"):
        sdk_component("ndk;28.2.13676358", "ndk/28.2.13676358")
    if stage == "dex": sdk()
    inputs = stages["runtime"][2] if stage == "runner" else []
    make(stages[stage][2], inputs)
    receipt(stage).parent.mkdir(parents=True, exist_ok=True)
    receipt(stage).write_text(json.dumps({"key": make_key(stage), "files": {p: sha(p) for p in stages[stage][2]}}))
    verify(stage)

cmd = sys.argv[1]
if cmd == "plan":
    with open(os.environ["GITHUB_OUTPUT"], "a") as out:
        for name in stages: print(f"{name}={make_key(name)}", file=out)
elif cmd in ("build", "verify"):
    (build if cmd == "build" else verify)(sys.argv[2])
elif cmd == "package":
    sdk()
    for name in stages: verify(name)
    # The archive already contains the NDK NOTICE when the runtime stage is restored.
    make(["build/aligned.apk"], [p for _, _, files in stages.values() for p in files])
else: raise SystemExit("Unknown command")
