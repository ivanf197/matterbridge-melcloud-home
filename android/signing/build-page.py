"""Build the offline owner's key generator; node-forge is bundled without network scripts."""
import base64
import hashlib
import io
import sys
import tarfile
import urllib.request
from pathlib import Path
url = "https://registry.npmjs.org/node-forge/-/node-forge-1.4.4.tgz"
with urllib.request.urlopen(url, timeout=90) as response:
    data = response.read()
digest = base64.b64encode(hashlib.sha512(data).digest()).decode()
if digest != "T6VRRpF3+czIGcXW/LOeoD7Ej28d8CF1UMEAbJyJRUtYMvyXAgxUPW2kbUibumvV9LiUQAznJOFyeYclzSJMMg==":
    raise ValueError("node-forge integrity mismatch")
with tarfile.open(fileobj=io.BytesIO(data), mode="r:gz") as package:
    js = package.extractfile("package/dist/forge.min.js").read().decode().split("//# sourceMappingURL=")[0]
    license_text = package.extractfile("package/LICENSE").read().decode()
page = Path(__file__).with_name("identity.template.html").read_text()
Path(sys.argv[1]).write_text(page.replace("/* BUNDLED_FORGE */", "/*\n" + license_text.replace("*/", "* /") + "\n*/\n" + js))
