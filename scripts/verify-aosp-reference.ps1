param([switch]$Fetch)
$ErrorActionPreference = 'Stop'
$referenceRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$manifestPath = Join-Path $referenceRoot 'reference/aosp/SOURCES.json'
$referenceManifest = Get-Content -LiteralPath $manifestPath -Raw | ConvertFrom-Json
foreach ($referenceEntry in $referenceManifest) {
    $targetPath = [IO.Path]::GetFullPath((Join-Path $referenceRoot $referenceEntry.target))
    if (-not $targetPath.StartsWith($referenceRoot + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
        throw "Reference path is outside this checkout: $($referenceEntry.target)"
    }
    if ($Fetch) {
        $referenceResponse = Invoke-WebRequest -Uri ($referenceEntry.url + '?format=TEXT') -TimeoutSec 30
        $referenceBytes = [Convert]::FromBase64String($referenceResponse.Content)
        $downloadHash = [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($referenceBytes)).ToLowerInvariant()
        if ($downloadHash -ne $referenceEntry.sha256) { throw "Upstream reference hash mismatch: $($referenceEntry.target)" }
        [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($targetPath)) | Out-Null
        [IO.File]::WriteAllBytes($targetPath, $referenceBytes)
    }
    $actualHash = (Get-FileHash -LiteralPath $targetPath -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($actualHash -ne $referenceEntry.sha256) { throw "Reference hash mismatch: $($referenceEntry.target)" }
    Write-Output "Verified $($referenceEntry.target)"
}
Write-Output "Verified $($referenceManifest.Count) immutable AOSP reference files."
