# Detached CMS signing of one canonical Director order.
# Run it only in the Director's own signing context. It creates and exports no
# key, signs one file after a typed confirmation and never overwrites.
[CmdletBinding()]
param(
    [string]$OrderPath,
    [string]$Thumbprint
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Security

function Read-DirectorOrder([byte[]]$Bytes) {
    if ($Bytes.Length -lt 2 -or $Bytes.Length -gt 262144 -or $Bytes[0] -ne 0x7B -or
        $Bytes[$Bytes.Length - 1] -ne 0x7D) {
        throw 'The file is not a Director order: expected one unpadded JSON object.'
    }
    $order = [Text.Encoding]::UTF8.GetString($Bytes) | ConvertFrom-Json
    if ($order.kind -cne 'DIRECTOR') { throw 'The file is not a Director order.' }
    return $order
}

function New-DirectorSignature([byte[]]$Bytes,
    [Security.Cryptography.X509Certificates.X509Certificate2]$Certificate) {
    if (-not $Certificate.HasPrivateKey) { throw 'The certificate has no private key in this context.' }
    if ($Certificate.GetKeyAlgorithm() -cne '1.2.840.113549.1.1.1' -or
        $Certificate.PublicKey.Key.KeySize -lt 3072) {
        throw 'Signing requires an RSA key of at least 3072 bits.'
    }
    $now = [DateTime]::UtcNow
    if ($Certificate.NotBefore.ToUniversalTime() -gt $now -or $Certificate.NotAfter.ToUniversalTime() -lt $now) {
        throw 'The certificate is outside its validity period.'
    }
    $content = [Security.Cryptography.Pkcs.ContentInfo]::new($Bytes)
    $cms = [Security.Cryptography.Pkcs.SignedCms]::new($content, $true)
    $signer = [Security.Cryptography.Pkcs.CmsSigner]::new($Certificate)
    $signer.DigestAlgorithm = [Security.Cryptography.Oid]::new('2.16.840.1.101.3.4.2.1')
    $signer.IncludeOption = [Security.Cryptography.X509Certificates.X509IncludeOption]::EndCertOnly
    # Not silent: a protected key must be able to prompt the Director.
    $cms.ComputeSignature($signer, $false)
    return , $cms.Encode()
}

function Get-Sha256Hex([byte[]]$Bytes) {
    $sha = [Security.Cryptography.SHA256]::Create()
    try {
        return [BitConverter]::ToString($sha.ComputeHash($Bytes)).Replace('-', '').ToLowerInvariant()
    } finally {
        $sha.Dispose()
    }
}

# Dot-sourcing loads the functions only.
if ($MyInvocation.InvocationName -eq '.') { return }

try {
    if ([Console]::IsInputRedirected -or -not [Environment]::UserInteractive) {
        throw 'Signing requires an interactive console in the Director''s own session.'
    }
    if ($Thumbprint -notmatch '^[0-9A-Fa-f]{40}$') { throw 'Supply the 40-character certificate thumbprint.' }
    $path = (Resolve-Path -LiteralPath $OrderPath).ProviderPath
    $bytes = [IO.File]::ReadAllBytes($path)
    $order = Read-DirectorOrder -Bytes $bytes
    $target = Join-Path (Split-Path -Parent $path) 'director.p7s'
    if (Test-Path -LiteralPath $target) { throw 'director.p7s already exists and is never overwritten.' }
    $certificate = Get-Item -LiteralPath "Cert:\CurrentUser\My\$Thumbprint"

    $order | ConvertTo-Json -Depth 4 | Write-Host
    Write-Host "Order SHA-256:       $(Get-Sha256Hex $bytes)"
    Write-Host "Certificate SHA-256: $(Get-Sha256Hex $certificate.RawData)"
    Write-Host "Certificate expires: $($certificate.NotAfter.ToUniversalTime().ToString('u'))"
    Write-Host 'Compare the order digest with the approval summary before confirming.'
    if ((Read-Host 'Type the authorization id to sign this exact order') -cne $order.authorizationId) {
        throw 'Confirmation differs; nothing was signed.'
    }
    $signature = New-DirectorSignature -Bytes $bytes -Certificate $certificate
    $stream = [IO.File]::Open($target, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write)
    try { $stream.Write($signature, 0, $signature.Length) } finally { $stream.Dispose() }
    Write-Host "Wrote $target"
} catch {
    [Console]::Error.WriteLine($_.Exception.Message)
    exit 2
}
