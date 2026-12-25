[CmdletBinding(PositionalBinding=$false)]
param(
    [ValidateSet('Production','Substitute')][string]$Mode = 'Production',
    [ValidateSet(3,4,5)][int]$Stage,
    [string]$Fixture
)
$ErrorActionPreference = 'Stop'

if ($Mode -ne 'Substitute') {
    throw 'B1 production activation is blocked pending independent review and Director authorization.'
}
if (-not $PSBoundParameters.ContainsKey('Stage') -or -not $Fixture) {
    throw 'A substitute stage and its isolated fixture directory are required.'
}

$python = 'C:\Python315\python.exe'
$worker = Join-Path (Split-Path (Split-Path $PSScriptRoot)) 'math/engine-numeric/audit/qualification_guard.py'
foreach ($file in @($python, $worker)) {
    $item = Get-Item -LiteralPath $file -Force
    while ($null -ne $item) {
        if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
            throw 'Guard, worker, and interpreter must not traverse a reparse point.'
        }
        if ($item -is [IO.FileInfo]) {
            $item = $item.Directory
        } else {
            $item = $item.Parent
        }
    }
}
& $python -I -S -B $worker --substitute $Stage $Fixture
exit $LASTEXITCODE
