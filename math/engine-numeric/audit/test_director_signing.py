"""Host tests of the Director-side signing helper with in-memory fixture keys only."""
import base64
import json
import subprocess
import tempfile
import unittest
from pathlib import Path

import sys
sys.path.insert(0, str(Path(__file__).resolve().parent))

import production_qualification as production
import qualification_guard as guard
from test_production_qualification import order_fixture

ROOT = Path(__file__).resolve().parents[3]
SIGNER = ROOT / "gradle/qualification/p05-b1-director-sign.ps1"

# Keys exist only in this process. No certificate store or key container is written.
HARNESS = r"""
$ErrorActionPreference = 'Stop'
$inputObject = [Console]::In.ReadToEnd() | ConvertFrom-Json
. $inputObject.script
try {
$data = [Convert]::FromBase64String($inputObject.payload)
$key = [Security.Cryptography.RSACng]::new([int]$inputObject.keySize)
$request = [Security.Cryptography.X509Certificates.CertificateRequest]::new('CN=B1 ephemeral host fixture', $key,
    [Security.Cryptography.HashAlgorithmName]::SHA256, [Security.Cryptography.RSASignaturePadding]::Pkcs1)
$now = [DateTimeOffset]::UtcNow
$cert = $request.CreateSelfSigned($now.AddMinutes(-5), $now.AddMinutes(60))
$null = Read-DirectorOrder -Bytes $data
$signature = New-DirectorSignature -Bytes $data -Certificate $cert
@{ DER = [Convert]::ToBase64String($cert.RawData); Signature = [Convert]::ToBase64String($signature) } | ConvertTo-Json
} catch {
    [Console]::Error.WriteLine($_.Exception.Message)
    exit 2
}
"""


def powershell(*arguments, **options):
    return subprocess.run([str(production.POWERSHELL), "-NoLogo", "-NoProfile", "-NonInteractive", *arguments],
                          capture_output=True, timeout=120, check=False, **options)


def sign(raw, key_size=3072):
    encoded = base64.b64encode(HARNESS.encode("utf-16-le")).decode("ascii")
    request = guard.encoded({"script": str(SIGNER), "payload": base64.b64encode(raw).decode("ascii"),
                             "keySize": key_size})
    return powershell("-EncodedCommand", encoded, input=request)


class DirectorSigningTest(unittest.TestCase):
    def test_signature_is_accepted_by_the_reviewed_verifier(self):
        raw = guard.encoded(order_fixture())
        result = sign(raw)
        self.assertEqual(0, result.returncode, result.stderr.decode(errors="replace"))
        produced = json.loads(result.stdout)
        production.verify_cms(raw, base64.b64decode(produced["Signature"]),
                              guard.sha(base64.b64decode(produced["DER"])), ROOT / production.VERIFIER)

    def test_key_below_3072_bits_is_refused(self):
        result = sign(guard.encoded(order_fixture()), key_size=2048)
        self.assertNotEqual(0, result.returncode)
        self.assertIn(b"RSA key of at least 3072 bits", result.stderr)

    def test_only_an_unpadded_director_order_is_signed(self):
        order = order_fixture()
        for name, raw in (("byte order mark", b"\xef\xbb\xbf" + guard.encoded(order)),
                          ("trailing newline", guard.encoded(order) + b"\n"),
                          ("other kind", guard.encoded({**order, "kind": "PLAN"}))):
            with self.subTest(name):
                result = sign(raw)
                self.assertNotEqual(0, result.returncode)
                self.assertIn(b"not a Director order", result.stderr)

    def test_headless_invocation_is_refused_and_writes_nothing(self):
        with tempfile.TemporaryDirectory() as temporary:
            order = Path(temporary) / "director.json"
            order.write_bytes(guard.encoded(order_fixture()))
            result = powershell("-File", str(SIGNER), "-OrderPath", str(order), "-Thumbprint", "0" * 40,
                                stdin=subprocess.DEVNULL)
            self.assertNotEqual(0, result.returncode)
            self.assertIn(b"interactive console", result.stderr)
            self.assertEqual(["director.json"], [child.name for child in Path(temporary).iterdir()])


if __name__ == "__main__":
    unittest.main()
