# P05-B1 Director trust provisioning procedure

**Status: PREPARED — NOT EXECUTED.** No Director certificate, private key, pin, order or
signature exists. Production activation is disabled in source. Only the Project Director may
carry out the steps below; no implementation or review agent may create, read or use the key.

## 1. Custody decision (required first)

A private key is independent only if the account that runs the engineering agents cannot use
it. That account on the current host is a member of the local Administrators group (not
elevated when observed on 2026-12-25).

| Option | Where the key lives | Assessment | Cost |
|---|---|---|---|
| A (recommended) | A separate computer the agents never access | Independent custody. Order file travels out, `director.p7s` travels back. | None if a second computer exists |
| B | A separate standard (non-administrator) Windows account on this PC, used only for signing | Independent against non-elevated processes of the agent account. Not against an administrator or a kernel-level compromise. | None |
| C | The agent account itself, with a password-protected key | **Not independent custody.** A process of the same account can capture the password or drive the prompt. | None |

Until the Director selects A or B, custody is **BLOCKED**. Choosing C requires the Director to
state in writing that independent custody is waived.

## 2. Create the signing certificate (in the chosen signing context only)

Choose your own subject name in place of `<SIGNING-NAME>`. The key is non-exportable, so it
cannot be backed up: if it is lost, create a new one and provision a new pin.

```powershell
$cert = New-SelfSignedCertificate -Type Custom -Subject 'CN=<SIGNING-NAME>' -KeyAlgorithm RSA -KeyLength 3072 -HashAlgorithm SHA256 -KeyUsage DigitalSignature -KeyExportPolicy NonExportable -KeyProtection ProtectHigh -CertStoreLocation Cert:\CurrentUser\My -NotAfter (Get-Date).AddDays(30)
```

`ProtectHigh` asks for a password when the key is used. This command has **not** been executed
on this project, so the prompt behaviour is unverified. If Windows rejects it, or signing
fails, stop and report the message; do not weaken the options yourself.

## 3. Export the public certificate and compute its fingerprint two ways

```powershell
Export-Certificate -Cert $cert -FilePath director-public.cer -Type CERT
```

```powershell
(Get-FileHash -LiteralPath director-public.cer -Algorithm SHA256).Hash.ToLowerInvariant()
```

```powershell
certutil -hashfile director-public.cer SHA256
```

The two 64-character values must be identical. Send only that value (and the expiry date) to
the Deputy Technical Director. Never send the private key, a PFX file or a password, and never
paste them into a chat. The public `.cer` file is not secret.

## 4. Pin provisioning (separate authorization)

A separately authorized, reviewed source change sets `DIRECTOR_CERT_SHA256` in
`math/engine-numeric/audit/production_qualification.py` to that fingerprint.
`PRODUCTION_ENABLED` is a second, separate decision. Neither may come from an environment
variable, a command-line argument or a file next to the order.

## 5. Sign one order

1. Write the three decision records described in section 5A of the qualification protocol.
2. The control-package tool writes `plan.json`, `preflight.json`, copies of the records and
   `director.json` for one stage, plus an approval summary. The order is **unsigned**.
3. Read the summary. Check stage, launch commit and tree, validity window, the three records,
   the advisory register identifiers, the task list and the order SHA-256.
4. In the signing context, from the repository root (for option A, from a folder holding the
   script, the order file and the three records; the script reads them from the order's folder):

```powershell
powershell -NoProfile -File gradle\qualification\p05-b1-director-sign.ps1 -OrderPath <path-to>\director.json -Thumbprint $cert.Thumbprint
```

The script checks the order's exact form and each record's digest, shows both with the
SHA-256 of the order, the certificate and itself, asks you to type the authorization id,
checks expiry again, writes `director.p7s` beside the order and never overwrites. It refuses to run without an interactive
console. Do not edit `director.json`: any change, including reformatting, is rejected.

## 6. Verify the signature before launch

Run from the repository root; set the folder and the fingerprint from step 3.

```powershell
$folder = 'tmp\p05-b1-qualification\stage-3'; $pin = '<64-HEX-FINGERPRINT>'; @{ payload = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$folder\director.json")); signature = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$folder\director.p7s")); pin = $pin } | ConvertTo-Json -Compress | powershell -NoProfile -NonInteractive -File gradle\qualification\p05-b1-verify-director.ps1
```

Expected output: `DIRECTOR_SIGNATURE_VERIFIED`. The launcher repeats this check itself.

## 7. Lifetimes, revocation and rotation

- Certificate: 30 days as created above. An expired certificate is rejected.
- Order: at most 24 hours between `validFromUtc` and `validUntilUtc`; one stage; one use. A
  consumed receipt is never retried.
- There is no revocation list. To withdraw authority: before launch, do not sign, or remove
  that unconsumed stage's `director.p7s`; for the whole trust anchor, revert the pin and keep
  `PRODUCTION_ENABLED = False` by a reviewed commit.
- Emergency disablement of the key: in the signing context,
  `Remove-Item Cert:\CurrentUser\My\<THUMBPRINT> -DeleteKey`. This cannot be undone and does
  not by itself change the pinned source.
- Rotation: create a new certificate, send the new fingerprint, provision it by a reviewed
  change. Orders signed with the old key stop verifying.

## 8. What this does not protect against

A process with administrator rights on the executor machine can alter the launcher, the
verifier or the pin and is outside this control. The signature establishes who approved an
exact order; it does not establish that the build inputs are free of malicious code.
