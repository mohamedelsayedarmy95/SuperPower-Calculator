[CmdletBinding(PositionalBinding=$false)]
param(
    [ValidateSet('Production','Substitute')][string]$Mode = 'Production',
    [ValidateSet(3,4,5)][int]$Stage,
    [string]$Fixture
)
$ErrorActionPreference = 'Stop'

function Assert-CanonicalHarnessFile([string]$Path) {
    if (-not [IO.Path]::IsPathRooted($Path) -or [IO.Path]::GetFullPath($Path) -cne $Path) {
        throw 'Harness path is not absolute and canonical.'
    }
    $item = Get-Item -LiteralPath $Path -Force
    if ($item -isnot [IO.FileInfo] -or $item.FullName -cne $Path) {
        throw 'Harness inputs must be canonical files.'
    }
    while ($null -ne $item) {
        if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
            throw 'Harness paths must not traverse a reparse point.'
        }
        $parent = if ($item -is [IO.FileInfo]) { $item.Directory } else { $item.Parent }
        if ($null -ne $parent) {
            $entry = @(Get-ChildItem -LiteralPath $parent.FullName -Force -Filter $item.Name |
                Where-Object { $_.Name -ceq $item.Name })
            if ($entry.Count -ne 1) {
                throw 'Harness path uses a case or alternate-name alias.'
            }
        }
        $item = $parent
    }
}

$workspace = Split-Path (Split-Path $PSScriptRoot)
$expectedEntry = Join-Path $workspace 'gradle\qualification\p05-b1-guard.ps1'
if ($PSCommandPath -cne $expectedEntry -or (Split-Path $PSCommandPath) -cne $PSScriptRoot) {
    throw 'Unexpected PowerShell guard entry location.'
}
Assert-CanonicalHarnessFile $PSCommandPath

if (-not $PSBoundParameters.ContainsKey('Stage')) {
    throw 'An explicit qualification stage is required.'
}
if ($Mode -eq 'Production' -and $PSBoundParameters.ContainsKey('Fixture')) {
    throw 'B1 production activation is blocked for any substitute fixture.'
}
if ($Mode -eq 'Substitute' -and -not $Fixture) {
    throw 'A substitute stage and its isolated fixture directory are required.'
}
$python = 'C:\Python315\python.exe'
$worker = Join-Path $workspace 'math\engine-numeric\audit\qualification_guard.py'
Assert-CanonicalHarnessFile $python
Assert-CanonicalHarnessFile $worker
if ($Mode -eq 'Production') {
    & $python -I -S -B $worker --production $Stage
} else {
    & $python -I -S -B $worker --substitute $Stage $Fixture
}
exit $LASTEXITCODE
