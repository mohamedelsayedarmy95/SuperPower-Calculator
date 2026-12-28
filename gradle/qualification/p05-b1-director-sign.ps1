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

$MissionId = 'CAL-P05-B1-LOCAL-QUALIFICATION'
$Workspace = 'D:\Job\calculator'
$DigestFields = @('planSha256', 'preflightSha256', 'guardSha256', 'observerSha256', 'cleanupSha256',
    'wrapperSha256', 'distributionSha256', 'environmentSha256', 'executablesSha256', 'commandSha256')
$OrderFields = $DigestFields + @('schema', 'kind', 'mission', 'stage', 'authorizationId', 'workspace', 'executor',
    'executorSid', 'launchCommit', 'launchTree', 'validFromUtc', 'validUntilUtc', 'receipt', 'riskDisposition',
    'advisoryDisposition', 'distributionDisposition')
# Order field, decision record file, decision, subject.
$Decisions = @(
    @('riskDisposition', 'risk-record.json', 'BOUNDED_OFFLINE_ACCEPT', 'CVE-2026-53914'),
    @('advisoryDisposition', 'advisory-record.json', 'BOUNDED_OFFLINE_ACCEPT', 'TOOLCHAIN_ADVISORY_REGISTER'),
    @('distributionDisposition', 'distribution-record.json', 'APPROVED_EXTRACTED_INVENTORY', 'Gradle-8.9'))

# The helper signs only what the launcher would accept: the same fields, types
# and limits, in the single byte form its encoder writes.
function Assert-Order([bool]$Condition, [string]$Reason) {
    if (-not $Condition) { throw "The file is not a Director order: $Reason." }
}

function Assert-Fields($Record, [string[]]$Expected, [string]$Name) {
    Assert-Order ($Record -is [Management.Automation.PSCustomObject]) "$Name is not an object"
    $found = [string[]]@($Record.PSObject.Properties.Name)
    $wanted = [string[]]@($Expected)
    [Array]::Sort($found, [StringComparer]::Ordinal)
    [Array]::Sort($wanted, [StringComparer]::Ordinal)
    Assert-Order (($found -join ',') -ceq ($wanted -join ',')) "$Name has missing or unknown fields"
}

function Assert-Text($Value, [string]$Pattern, [string]$Name) {
    Assert-Order ($Value -is [string] -and $Value -cmatch "\A(?:$Pattern)\z") "$Name is invalid"
}

function Read-OrderTime($Value, [string]$Name) {
    Assert-Text $Value '[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z' $Name
    $parsed = [DateTime]::MinValue
    $styles = [Globalization.DateTimeStyles]'AssumeUniversal, AdjustToUniversal'
    Assert-Order ([DateTime]::TryParseExact($Value, "yyyy-MM-dd'T'HH:mm:ss'Z'",
        [Globalization.CultureInfo]::InvariantCulture, $styles, [ref]$parsed)) "$Name is invalid"
    return $parsed
}

# Ordinal key order and no spaces. Only integers, strings and objects reach it.
function ConvertTo-CanonicalJson($Value) {
    if ($Value -is [int]) { return $Value.ToString([Globalization.CultureInfo]::InvariantCulture) }
    if ($Value -is [string]) { return '"' + $Value.Replace('\', '\\').Replace('"', '\"') + '"' }
    $names = [string[]]@($Value.PSObject.Properties.Name)
    [Array]::Sort($names, [StringComparer]::Ordinal)
    $members = foreach ($name in $names) {
        (ConvertTo-CanonicalJson $name) + ':' + (ConvertTo-CanonicalJson $Value.$name)
    }
    return '{' + ($members -join ',') + '}'
}

function Read-DirectorOrder([byte[]]$Bytes) {
    Assert-Order ($Bytes.Length -ge 2 -and $Bytes.Length -le 262144) 'unexpected size'
    $text = [Text.Encoding]::GetEncoding(28591).GetString($Bytes)
    Assert-Order ($text -cmatch '\A\{[\x20-\x7E]*\}\z') 'expected one unpadded ASCII JSON object'
    try { $order = $text | ConvertFrom-Json } catch { $order = $null }
    Assert-Order ($null -ne $order) 'invalid JSON'
    Assert-Fields $order $OrderFields 'the order'
    Assert-Order ($order.schema -is [int] -and $order.schema -eq 1) 'schema is not 1'
    Assert-Order ($order.kind -ceq 'DIRECTOR') 'kind is not DIRECTOR'
    Assert-Order ($order.mission -ceq $MissionId) 'another mission'
    Assert-Order ($order.stage -is [int] -and @(3, 4, 5) -contains $order.stage) 'unknown stage'
    Assert-Order ($order.workspace -ceq $Workspace) 'another workspace'
    Assert-Text $order.executor '[A-Za-z0-9_.\\-]{1,120}' 'executor'
    Assert-Text $order.executorSid 'S-1-(?:[0-9]+-)+[0-9]+' 'executor SID'
    Assert-Text $order.authorizationId '[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}' 'authorization id'
    foreach ($name in $DigestFields) { Assert-Text $order.$name '[0-9a-f]{64}' $name }
    Assert-Text $order.launchCommit '[0-9a-f]{40}' 'launch commit'
    Assert-Text $order.launchTree '[0-9a-f]{40}' 'launch tree'
    Assert-Order ($order.receipt -ceq "tmp/p05-b1-qualification/stage-$($order.stage)/invocation.receipt") `
        'receipt path differs'
    $from = Read-OrderTime $order.validFromUtc 'validFromUtc'
    $until = Read-OrderTime $order.validUntilUtc 'validUntilUtc'
    Assert-Order ($until -gt $from -and ($until - $from).TotalHours -le 24) 'validity window is not within one day'
    foreach ($entry in $Decisions) {
        $field, $file, $decision, $subject = $entry
        Assert-Fields $order.$field @('decision', 'subject', 'decisionId', 'recordSha256') $field
        Assert-Order ($order.$field.decision -ceq $decision -and $order.$field.subject -ceq $subject) `
            "$field is outside scope"
        Assert-Text $order.$field.decisionId '[A-Za-z0-9_./:-]{1,128}' "$field decision id"
        Assert-Text $order.$field.recordSha256 '[0-9a-f]{64}' "$field record digest"
    }
    Assert-Order ((ConvertTo-CanonicalJson $order) -ceq $text) 'not in canonical form'
    return $order
}

# The signature covers each record's digest, so the Director must see the record
# that has that digest. The launcher checks the record's content.
function Read-DecisionRecords($Order, [string]$Folder) {
    foreach ($entry in $Decisions) {
        $field, $file = $entry[0], $entry[1]
        $bytes = Read-OrderFile -Path (Join-Path $Folder $file)
        if ((Get-Sha256Hex $bytes) -cne $Order.$field.recordSha256) {
            throw "$file differs from the digest in the order; nothing is signed."
        }
        "$($file): $([Text.Encoding]::UTF8.GetString($bytes))"
    }
}

function Assert-OrderCurrent($Order, [DateTime]$Now) {
    if ($Now -ge (Read-OrderTime $Order.validUntilUtc 'validUntilUtc')) {
        throw 'The order has expired; nothing is signed.'
    }
}

function Test-Confirmation([string]$Typed, [string]$Expected) {
    return $Expected.Length -gt 0 -and $Typed -ceq $Expected
}

# Read once, bounded, from a regular file that no link redirects. The bytes
# returned here are the bytes displayed and signed.
function Read-OrderFile([string]$Path) {
    $item = Get-Item -LiteralPath $Path -Force
    if ($item -isnot [IO.FileInfo]) { throw 'The order path is not a file.' }
    $entry = $item
    while ($null -ne $entry) {
        if ($entry.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw 'The order path crosses a reparse point.' }
        if ($entry -is [IO.FileInfo]) { $entry = $entry.Directory } else { $entry = $entry.Parent }
    }
    $stream = [IO.File]::Open($item.FullName, 'Open', 'Read', 'Read')
    try {
        if ($stream.Length -gt 262144) { throw 'The order file is too large.' }
        $bytes = [byte[]]::new($stream.Length)
        $done = 0
        while ($done -lt $bytes.Length) {
            $count = $stream.Read($bytes, $done, $bytes.Length - $done)
            if ($count -le 0) { throw 'The order file changed while it was read.' }
            $done += $count
        }
    } finally {
        $stream.Dispose()
    }
    return , $bytes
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
    $bytes = Read-OrderFile -Path $path
    $order = Read-DirectorOrder -Bytes $bytes
    Assert-OrderCurrent -Order $order -Now ([DateTime]::UtcNow)
    $target = Join-Path (Split-Path -Parent $path) 'director.p7s'
    if (Test-Path -LiteralPath $target) { throw 'director.p7s already exists and is never overwritten.' }
    $records = @(Read-DecisionRecords -Order $order -Folder (Split-Path -Parent $path))
    $certificate = Get-Item -LiteralPath "Cert:\CurrentUser\My\$Thumbprint"

    Write-Host 'Exact bytes to be signed:'
    Write-Host ([Text.Encoding]::ASCII.GetString($bytes))
    Write-Host 'The same content, one field per line:'
    $order | ConvertTo-Json -Depth 4 | Write-Host
    Write-Host 'The decision records this signature binds:'
    $records | Write-Host
    Write-Host "Order SHA-256:       $(Get-Sha256Hex $bytes)"
    Write-Host "Certificate SHA-256: $(Get-Sha256Hex $certificate.RawData)"
    Write-Host "Certificate expires: $($certificate.NotAfter.ToUniversalTime().ToString('u'))"
    Write-Host "Helper SHA-256:      $(Get-Sha256Hex ([IO.File]::ReadAllBytes($PSCommandPath)))"
    Write-Host 'Compare the order and helper digests with the approval summary before confirming.'
    $typed = Read-Host 'Type the authorization id to sign this exact order'
    if (-not (Test-Confirmation -Typed $typed -Expected $order.authorizationId)) {
        throw 'Confirmation differs; nothing was signed.'
    }
    Assert-OrderCurrent -Order $order -Now ([DateTime]::UtcNow)
    $signature = New-DirectorSignature -Bytes $bytes -Certificate $certificate
    $stream = [IO.File]::Open($target, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write)
    try { $stream.Write($signature, 0, $signature.Length) } finally { $stream.Dispose() }
    Write-Host "Wrote $target"
} catch {
    [Console]::Error.WriteLine($_.Exception.Message)
    exit 2
}
