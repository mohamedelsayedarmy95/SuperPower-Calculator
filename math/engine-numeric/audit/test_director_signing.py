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
from test_production_qualification import order_fixture, record_fixtures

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


# Runs the helper's own checks on many candidate files in one process.
CHECKS = r"""
$ErrorActionPreference = 'Stop'
$inputObject = [Console]::In.ReadToEnd() | ConvertFrom-Json
. $inputObject.script
$results = @{}
foreach ($case in $inputObject.cases.PSObject.Properties) {
    try {
        $order = Read-DirectorOrder -Bytes ([Convert]::FromBase64String($case.Value))
        if (Get-Command Assert-OrderCurrent -ErrorAction SilentlyContinue) {
            Assert-OrderCurrent -Order $order -Now ([DateTime]::Parse($inputObject.now).ToUniversalTime())
        }
        $results[$case.Name] = 'ACCEPTED'
    } catch {
        $results[$case.Name] = $_.Exception.Message
    }
}
$confirmations = @{}
foreach ($case in $inputObject.confirmations.PSObject.Properties) {
    $confirmations[$case.Name] = [bool](Test-Confirmation -Typed $case.Value -Expected $inputObject.expected)
}
@{ orders = $results; confirmations = $confirmations } | ConvertTo-Json -Compress
"""


FILE_CHECKS = r"""
$ErrorActionPreference = 'Stop'
$inputObject = [Console]::In.ReadToEnd() | ConvertFrom-Json
. $inputObject.script
$results = @{}
foreach ($case in $inputObject.paths.PSObject.Properties) {
    try {
        $results[$case.Name] = "READ $((Read-OrderFile -Path $case.Value).Length)"
    } catch {
        $results[$case.Name] = $_.Exception.Message
    }
}
$results | ConvertTo-Json -Compress
"""


RECORD_CHECKS = r"""
$ErrorActionPreference = 'Stop'
$inputObject = [Console]::In.ReadToEnd() | ConvertFrom-Json
. $inputObject.script
try {
    $order = Read-DirectorOrder -Bytes ([Convert]::FromBase64String($inputObject.order))
    $outcome = @(Read-DecisionRecords -Order $order -Folder $inputObject.folder) -join "`n"
} catch {
    $outcome = $_.Exception.Message
}
@{ outcome = $outcome } | ConvertTo-Json -Compress
"""


def run_checks(cases, now="2026-12-25T15:00:00Z", confirmations=None, expected=""):
    script = base64.b64encode(CHECKS.encode("utf-16-le")).decode("ascii")
    request = guard.encoded({"script": str(SIGNER), "now": now, "expected": expected,
                             "confirmations": confirmations or {},
                             "cases": {name: base64.b64encode(raw).decode("ascii") for name, raw in cases.items()}})
    result = powershell("-EncodedCommand", script, input=request)
    if result.returncode:
        raise AssertionError(result.stderr.decode(errors="replace"))
    return json.loads(result.stdout)


def malformed_orders():
    """Files the launcher would refuse, so the helper must refuse to sign them."""
    order = order_fixture()
    good = guard.encoded(order)

    def with_field(key, value):
        return guard.encoded({**order, key: value})

    def with_record(key, **changes):
        return with_field(key, {**order[key], **changes})

    return {
        "empty authorization id": with_field("authorizationId", ""),
        "authorization id not a uuid": with_field("authorizationId", "approved"),
        "uppercase uuid": with_field("authorizationId", order["authorizationId"].upper()),
        "missing field": guard.encoded({k: v for k, v in order.items() if k != "executorSid"}),
        "extra field": with_field("note", "x"),
        "key in another case": good.replace(b'"mission"', b'"Mission"'),
        "duplicate key": good.replace(b'"kind":"DIRECTOR"', b'"kind":"DIRECTOR","kind":"DIRECTOR"'),
        "duplicate key with a second value": good.replace(b'"stage":4', b'"stage":5,"stage":4'),
        "stage as text": with_field("stage", "4"),
        "unknown stage": with_field("stage", 6),
        "schema as fraction": good.replace(b'"schema":1', b'"schema":1.0'),
        "schema as boolean": with_field("schema", True),
        "other mission": with_field("mission", "CAL-P04"),
        "other workspace": with_field("workspace", "D:\\Job\\Calculator"),
        "executor with a space": with_field("executor", "FIXTURE host"),
        "malformed sid": with_field("executorSid", "S-2-5"),
        "short digest": with_field("planSha256", "0" * 63),
        "uppercase digest": with_field("guardSha256", "A" * 64),
        "trailing newline in a digest": with_field("guardSha256", "0" * 64 + "\n"),
        "digest as list": with_field("guardSha256", ["0" * 64]),
        "malformed commit": with_field("launchCommit", "a" * 39),
        "receipt of another stage": with_field("receipt", "tmp/p05-b1-qualification/stage-3/invocation.receipt"),
        "impossible date": with_field("validFromUtc", "2026-13-01T00:00:00Z"),
        "offset instead of Z": with_field("validFromUtc", "2026-12-25T12:00:00+00:00"),
        "window over one day": with_field("validUntilUtc", "2026-12-26T12:00:01Z"),
        "window not positive": with_field("validUntilUtc", order["validFromUtc"]),
        "other risk subject": with_record("riskDisposition", subject="CVE-2000-0001"),
        "other distribution decision": with_record("distributionDisposition", decision="NONE"),
        "empty decision id": with_record("riskDisposition", decisionId=""),
        "extra decision field": with_record("riskDisposition", note="x"),
        "decision as text": with_field("riskDisposition", "BOUNDED_OFFLINE_ACCEPT"),
        "no advisory decision": guard.encoded({k: v for k, v in order.items() if k != "advisoryDisposition"}),
        "malformed record digest": with_record("advisoryDisposition", recordSha256="a" * 63),
        "space between tokens": good.replace(b'"stage":4', b'"stage": 4'),
        "escaped letter": good.replace(b'"DIRECTOR"', b'"\\u0044IRECTOR"'),
        "keys out of order": json.dumps(dict(reversed(sorted(order.items()))), separators=(",", ":")).encode(),
    }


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

    # Regression for CAP11-F05.
    def test_only_an_order_the_launcher_would_accept_passes_the_helper(self):
        cases = malformed_orders()
        cases["control"] = guard.encoded(order_fixture())
        results = run_checks(cases)["orders"]
        for name, raw in cases.items():
            with self.subTest(name):
                if name == "control":
                    self.assertEqual("ACCEPTED", results[name])
                    continue
                self.assertNotEqual(guard.encoded(order_fixture()), raw)
                self.assertIn("not a Director order", results[name])

    # Regression for CAP11-F05.
    def test_an_expired_order_is_not_signed(self):
        results = run_checks({"order": guard.encoded(order_fixture())}, now="2026-12-25T20:00:00Z")["orders"]
        self.assertIn("expired", results["order"])

    # Regression for CAP11-F05.
    def test_confirmation_must_be_the_exact_authorization_id(self):
        expected = order_fixture()["authorizationId"]
        confirmations = run_checks({}, expected=expected, confirmations={
            "exact": expected, "empty": "", "space": expected + " ", "upper": expected.upper()})["confirmations"]
        self.assertEqual({"exact": True, "empty": False, "space": False, "upper": False}, confirmations)
        self.assertFalse(run_checks({}, expected="", confirmations={"empty": ""})["confirmations"]["empty"])

    # Regression for CAP11-F06: the Director sees the records whose digests are signed.
    def test_only_the_records_named_by_the_order_are_shown(self):
        with tempfile.TemporaryDirectory() as temporary:
            folder = Path(temporary).resolve()
            records = record_fixtures(order_fixture())
            for name, content in records.items():
                (folder / name).write_bytes(content)
            script = base64.b64encode(RECORD_CHECKS.encode("utf-16-le")).decode("ascii")
            request = guard.encoded({"script": str(SIGNER), "folder": str(folder),
                                     "order": base64.b64encode(guard.encoded(order_fixture())).decode("ascii")})

            def shown():
                result = powershell("-EncodedCommand", script, input=request)
                self.assertEqual(0, result.returncode, result.stderr.decode(errors="replace"))
                return json.loads(result.stdout)["outcome"]

            text = shown()
            for name, content in records.items():
                self.assertIn(f"{name}: {content.decode()}", text)
            (folder / "advisory-record.json").write_bytes(records["advisory-record.json"] + b" ")
            self.assertIn("differs from the digest", shown())
            (folder / "advisory-record.json").unlink()
            self.assertNotIn("risk-record.json", shown())

    # Regression for CAP11-F05.
    def test_only_a_bounded_regular_file_outside_reparse_points_is_read(self):
        with tempfile.TemporaryDirectory() as temporary:
            base = Path(temporary).resolve()
            (base / "real").mkdir()
            (base / "real" / "director.json").write_bytes(b"{}")
            (base / "large.json").write_bytes(b" " * 262145)
            subprocess.run([str(production.SYSTEM / "cmd.exe"), "/d", "/c", "mklink", "/J",
                            str(base / "junction"), str(base / "real")], check=True, capture_output=True)
            paths = {"file": base / "real" / "director.json", "directory": base / "real",
                     "too large": base / "large.json", "through a junction": base / "junction" / "director.json"}
            script = base64.b64encode(FILE_CHECKS.encode("utf-16-le")).decode("ascii")
            request = guard.encoded({"script": str(SIGNER), "paths": {k: str(v) for k, v in paths.items()}})
            result = powershell("-EncodedCommand", script, input=request)
            (base / "junction").rmdir()  # removes the link only, before the tree is cleaned up
            self.assertEqual(0, result.returncode, result.stderr.decode(errors="replace"))
            outcomes = json.loads(result.stdout)
            self.assertEqual("READ 2", outcomes["file"])
            self.assertIn("not a file", outcomes["directory"])
            self.assertIn("too large", outcomes["too large"])
            self.assertIn("reparse point", outcomes["through a junction"])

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
