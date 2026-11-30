"""Sign a CI APK exclusively with the owner's enrolled Android identity."""
import base64
import hashlib
import json
import os
import re
from pathlib import Path
import subprocess
import sys
import tempfile

source, output = sys.argv[1:3]
identity = json.loads(os.environ.pop("ANDROID_SIGNING_IDENTITY"))
tools = Path(os.environ["ANDROID_HOME"]) / "build-tools/37.0.0"
with tempfile.TemporaryDirectory() as folder:
    key, cert = (Path(folder) / name for name in ("key.der", "cert.der"))
    for file, field in ((key, "key"), (cert, "cert")):
        file.write_bytes(base64.b64decode(identity[field], validate=True))
        file.chmod(0o600)
    expected = (Path(__file__).resolve().parents[1] / "signing/certificate.sha256").read_text().strip()
    if hashlib.sha256(cert.read_bytes()).hexdigest() != expected:
        raise ValueError("Signing identity differs from the installed app certificate")
    subprocess.run([tools / "apksigner", "sign", "--key", key, "--cert", cert, "--out", output, source], check=True)
    verification = subprocess.check_output([tools / "apksigner", "verify", "--verbose", "--print-certs-pem", output], text=True)
    pem_blocks = re.findall(r"-----BEGIN CERTIFICATE-----([^-]+)-----END CERTIFICATE-----", verification)
    actual = {hashlib.sha256(base64.b64decode(block)).hexdigest() for block in pem_blocks}
    if actual != {expected}:
        raise ValueError("Unexpected Android signing certificate")
    print("Verified signing certificate SHA-256", expected)
subprocess.run([tools / "zipalign", "-c", "-P", "16", "4", output], check=True)
subprocess.run(["unzip", "-tq", output], check=True)
