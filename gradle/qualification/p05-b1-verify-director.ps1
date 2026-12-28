# Detached CMS verification using Windows .NET. The launcher supplies the
# trusted pin from reviewed source, never from an authorization file.
$ErrorActionPreference = 'Stop'

function ConvertFrom-Hex([string]$Hex) {
    return , [byte[]]@(for ($i = 0; $i -lt $Hex.Length; $i += 2) { [Convert]::ToByte($Hex.Substring($i, 2), 16) })
}

# One DER element with a minimal definite length.
function New-Der([byte]$Tag, [byte[]]$Content) {
    $length = [Collections.Generic.List[byte]]::new()
    if ($Content.Length -lt 0x80) {
        $length.Add([byte]$Content.Length)
    } else {
        for ($rest = $Content.Length; $rest -gt 0; $rest = $rest -shr 8) { $length.Insert(0, [byte]($rest -band 0xFF)) }
        $length.Insert(0, [byte](0x80 -bor $length.Count))
    }
    return , [byte[]](@($Tag) + $length.ToArray() + $Content)
}

# Offsets of one element. Used only on the certificate, after its pin matched.
function Get-DerElement([byte[]]$Bytes, [int]$Offset) {
    $length = [int]$Bytes[$Offset + 1]
    $header = 2
    if ($length -ge 0x80) {
        $count = $length - 0x80
        $length = 0
        for ($i = 0; $i -lt $count; $i++) { $length = $length * 256 + $Bytes[$Offset + 2 + $i] }
        $header += $count
    }
    return @{ Tag = $Bytes[$Offset]; Start = $Offset; Content = $Offset + $header; End = $Offset + $header + $length }
}

# The signer identifier: the issuer name and serial number exactly as the
# certificate encodes them.
function Get-IssuerAndSerial([byte[]]$Certificate) {
    $body = Get-DerElement $Certificate (Get-DerElement $Certificate 0).Content
    $serial = Get-DerElement $Certificate $body.Content
    if ($serial.Tag -eq 0xA0) { $serial = Get-DerElement $Certificate $serial.End }
    $algorithm = Get-DerElement $Certificate $serial.End
    $issuer = Get-DerElement $Certificate $algorithm.End
    $content = [byte[]]($Certificate[$issuer.Start..($issuer.End - 1)] + $Certificate[$serial.Start..($serial.End - 1)])
    return , (New-Der 0x30 $content)
}

# The only envelope the reviewed signing helper produces: detached data, SHA-256,
# one certificate, no revocation list, one signer named by issuer and serial, no
# signed or unsigned attributes, rsaEncryption. Every length is minimal.
function Get-ApprovedEnvelope([byte[]]$Certificate, [byte[]]$SignatureValue) {
    $version = ConvertFrom-Hex '020101'
    $sha256 = ConvertFrom-Hex '300d06096086480165030402010500'
    $rsa = ConvertFrom-Hex '300d06092a864886f70d0101010500'
    $detachedData = ConvertFrom-Hex '300b06092a864886f70d010701'
    $signedDataType = ConvertFrom-Hex '06092a864886f70d010702'
    $signer = New-Der 0x30 ($version + (Get-IssuerAndSerial $Certificate) + $sha256 + $rsa +
        (New-Der 0x04 $SignatureValue))
    $signedData = New-Der 0x30 ($version + (New-Der 0x31 $sha256) + $detachedData +
        (New-Der 0xA0 $Certificate) + (New-Der 0x31 $signer))
    return , (New-Der 0x30 ($signedDataType + (New-Der 0xA0 $signedData)))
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
    # One certificate and one signature of any accepted RSA size fit well inside.
    if ($signature.Length -gt 16384) { throw 'Oversized envelope.' }
    $content = [System.Security.Cryptography.Pkcs.ContentInfo]::new($body)
    $cms = [System.Security.Cryptography.Pkcs.SignedCms]::new($content, $true)
    $cms.Decode($signature)
    if ($cms.Certificates.Count -ne 1) { throw 'Expected one embedded certificate.' }
    $cert = $cms.Certificates[0]
    if ($cert.GetKeyAlgorithm() -cne '1.2.840.113549.1.1.1' -or $cert.PublicKey.Key.KeySize -lt 3072) {
        throw 'Unapproved signer key.'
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
    # The .NET decoder tolerates many encodings of one message. Rebuild the single
    # approved encoding around the signature value and require identical bytes.
    $width = ($cert.PublicKey.Key.KeySize + 7) -shr 3
    if ($signature.Length -le $width) { throw 'Truncated envelope.' }
    $value = [byte[]]::new($width)
    [Array]::Copy($signature, $signature.Length - $width, $value, 0, $width)
    $approved = Get-ApprovedEnvelope $cert.RawData $value
    if ([Convert]::ToBase64String($approved) -cne [Convert]::ToBase64String($signature)) {
        throw 'Envelope differs from the approved CMS profile.'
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
