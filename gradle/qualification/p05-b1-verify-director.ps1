# Detached CMS verification using Windows .NET. The launcher supplies the
# trusted pin from reviewed source, never from an authorization file.
$ErrorActionPreference = 'Stop'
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
    $content = [System.Security.Cryptography.Pkcs.ContentInfo]::new($body)
    $cms = [System.Security.Cryptography.Pkcs.SignedCms]::new($content, $true)
    $cms.Decode($signature)
    if (-not $cms.Detached -or $cms.SignerInfos.Count -ne 1) {
        throw 'Expected one detached signer.'
    }
    $signer = $cms.SignerInfos[0]
    $cert = $signer.Certificate
    if ($null -eq $cert -or $signer.CounterSignerInfos.Count -ne 0 -or
        $signer.DigestAlgorithm.Value -ne '2.16.840.1.101.3.4.2.1' -or
        $cert.GetKeyAlgorithm() -ne '1.2.840.113549.1.1.1' -or $cert.PublicKey.Key.KeySize -lt 3072) {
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
