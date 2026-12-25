# Detached CMS verification using Windows .NET. The launcher supplies the
# trusted pin from reviewed source, never from an authorization file.
$ErrorActionPreference = 'Stop'

# The .NET decoder ignores bytes after the envelope and accepts indefinite
# lengths. Require exactly one definite-length SEQUENCE and nothing else.
function Test-SingleDerElement([byte[]]$Bytes) {
    if ($Bytes.Length -lt 2 -or $Bytes[0] -ne 0x30) { return $false }
    $length = [long]$Bytes[1]
    $header = 2
    if ($length -ge 0x80) {
        $count = [int]($length - 0x80)
        if ($count -lt 1 -or $count -gt 3 -or $Bytes.Length -lt 2 + $count) { return $false }
        $length = [long]0
        for ($i = 0; $i -lt $count; $i++) { $length = $length * 256 + $Bytes[2 + $i] }
        $header += $count
    }
    return ($header + $length) -eq $Bytes.Length
}

try {
    Add-Type -AssemblyName System.Security
    $buffer = New-Object char[] 750001
    $count = [Console]::In.ReadBlock($buffer, 0, $buffer.Length)
    if ($count -eq 0 -or $count -ge $buffer.Length) {
        throw 'Invalid CMS verifier input size.'
    }
    $request = [string]::new($buffer, 0, $count) | ConvertFrom-Json
    if ($request.pin -cnotmatch '^[0-9a-f]{64}$') {
        throw 'No valid certificate pin.'
    }
    $body = [Convert]::FromBase64String($request.payload)
    $signature = [Convert]::FromBase64String($request.signature)
    if (-not (Test-SingleDerElement $signature)) { throw 'Malformed or padded envelope.' }
    # Read the envelope on its own first. An object built around the caller's
    # content reports that content type and detached flag, not the message's.
    $envelope = [System.Security.Cryptography.Pkcs.SignedCms]::new()
    $envelope.Decode($signature)
    if ($envelope.ContentInfo.ContentType.Value -cne '1.2.840.113549.1.7.1' -or
        $envelope.ContentInfo.Content.Length -ne 0) {
        throw 'Expected detached data content.'
    }
    if ($envelope.SignerInfos.Count -ne 1 -or $envelope.Certificates.Count -ne 1) {
        throw 'Expected one signer and one embedded certificate.'
    }
    $content = [System.Security.Cryptography.Pkcs.ContentInfo]::new($body)
    $cms = [System.Security.Cryptography.Pkcs.SignedCms]::new($content, $true)
    $cms.Decode($signature)
    $signer = $cms.SignerInfos[0]
    $cert = $signer.Certificate
    if ($null -eq $cert -or $signer.CounterSignerInfos.Count -ne 0 -or $signer.UnsignedAttributes.Count -ne 0) {
        throw 'Unexpected CMS signer structure.'
    }
    if ([Convert]::ToBase64String($cert.RawData) -cne
        [Convert]::ToBase64String($envelope.Certificates[0].RawData)) {
        throw 'The embedded certificate is not the signer certificate.'
    }
    # SHA-256 with RSA PKCS#1 v1.5, under either identifier CMS permits.
    if ($signer.DigestAlgorithm.Value -cne '2.16.840.1.101.3.4.2.1' -or
        @('1.2.840.113549.1.1.1', '1.2.840.113549.1.1.11') -cnotcontains $signer.SignatureAlgorithm.Value -or
        $cert.GetKeyAlgorithm() -cne '1.2.840.113549.1.1.1' -or $cert.PublicKey.Key.KeySize -lt 3072) {
        throw 'Unapproved CMS signer or algorithm.'
    }
    $sha = [Security.Cryptography.SHA256]::Create()
    try {
        $pin = [BitConverter]::ToString($sha.ComputeHash($cert.RawData)).Replace('-', '').ToLowerInvariant()
    } finally {
        $sha.Dispose()
    }
    if ($pin -cne $request.pin) { throw 'Untrusted Director certificate.' }
    $now = [DateTime]::UtcNow
    if ($cert.NotBefore.ToUniversalTime() -gt $now -or $cert.NotAfter.ToUniversalTime() -lt $now) {
        throw 'Director certificate is outside validity.'
    }
    # Pin the exact Director certificate and verify the detached bytes.
    # Do not use the machine trust store as an alternate Director authority.
    $cms.CheckSignature($true)
    Write-Output 'DIRECTOR_SIGNATURE_VERIFIED'
    exit 0
} catch {
    [Console]::Error.WriteLine('Director authority signature verification failed.')
    exit 2
}
