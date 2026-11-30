"""Package the upstream JS payload or add install-time native code to an APK."""
import shutil
import sys
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

out = Path(sys.argv[2])
if sys.argv[1] == "bundle":
    root = Path("build/npm/node_modules")
    if not (root / "matterbridge/bin/matterbridge.js").is_file():
        raise RuntimeError("Incomplete npm install")
    with ZipFile(out, "w", compression=ZIP_DEFLATED, compresslevel=4) as z:
        for p in sorted(root.rglob("*")):
            if p.is_symlink() or ".bin" in p.parts or not p.is_file():
                continue
            if p.suffix in {".node", ".so", ".dll", ".dylib"}:
                raise ValueError(f"Platform-specific dependency needs Android packaging: {p}")
            z.write(p, p.relative_to(root.parent))
elif sys.argv[1] == "apk":
    shutil.copyfile("build/resources.apk", out)
    with ZipFile(out, "a", compression=ZIP_DEFLATED) as z:
        for src, dst in [
            ("build/assets/ui-bundle.zip", "bundle.zip"), ("build/assets/bundle.id", "bundle.id"),
            ("runtime/bridge.cjs", "bridge.cjs"), ("../scripts/g0-diagnostics.mjs", "g0-diagnostics.mjs"),
            ("../examples/g0-example.config.json", "example.json"),
        ]:
            z.write(src, "assets/" + dst, compress_type=0 if dst == "bundle.zip" else ZIP_DEFLATED)
        z.write("build/dex/classes.dex", "classes.dex")
        for p in sorted(Path("build/native").glob("*.so")):
            z.write(p, "lib/arm64-v8a/" + p.name)
        z.write("build/licenses/node.txt", "assets/licenses/Node.txt")
        z.write("build/licenses/mobile.txt", "assets/licenses/NodeMobile.txt")
        z.write(sys.argv[3], "assets/licenses/NDK.txt")
else:
    raise ValueError(sys.argv[1])
