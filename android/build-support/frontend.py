"""Apply a presentation-only Android overlay to the pinned upstream frontend."""
import hashlib
from pathlib import Path
import shutil
import subprocess
import sys
from zipfile import ZIP_DEFLATED, ZipFile

def adapt(source, dest):
    folder = "node_modules/matterbridge/apps/frontend/build/"
    with ZipFile(source) as archive:
        index = archive.read(folder + "index.html").decode()
        asset = "assets/index-BqzTF0Qk.js"
        js = archive.read(folder + asset).decode()
    for field in ("cpuUsage", "processCpuUsage"):
        value = "e." + field
        old = value + ".toFixed(2)+` %`"
        if js.count(old) != 1:
            raise ValueError(f"Review frontend CPU formatter for {field} when changing upstream")
        js = js.replace(old, f'(Number.isFinite({value})?{old}:"—")')
    digest = hashlib.sha256(js.encode()).hexdigest()[:16]
    new_asset = f"assets/index-{digest}.js"
    if index.count(asset) != 1:
        raise ValueError("Unexpected frontend module entry")
    index = index.replace(asset, new_asset)
    # Load before the module: an unmounted root otherwise leaves nothing to inspect on a phone.
    index = index.replace("<head>", '<head>\n    <script src="./g0-ui-status.js"></script>', 1)
    shutil.copyfile(source, dest)
    subprocess.run(["zip", "-qd", str(dest), folder + "index.html", folder + asset], check=True)
    with ZipFile(dest, "a", compression=ZIP_DEFLATED) as out:
        out.writestr(folder + "index.html", index)
        out.writestr(folder + new_asset, js)
        out.write(Path(__file__).with_name("ui-status.js"), folder + "g0-ui-status.js")

if __name__ == "__main__":
    adapt(Path(sys.argv[1]), Path(sys.argv[2]))
