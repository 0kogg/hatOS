# Pulls runtime audio & proprietary APK resources into gitignored extracted/
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$soundsDir = Join-Path $root "extracted\sounds"
New-Item -ItemType Directory -Force -Path $soundsDir | Out-Null

$aospBase = "https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android17-qpr2-release/data/sounds/effects"
$files = @(
    @{ Remote = "Lock.ogg"; Local = "Lock.ogg" },
    @{ Remote = "Unlock.ogg"; Local = "Unlock.ogg" },
    @{ Remote = "Effect_Tick.ogg"; Local = "Effect_Tick.ogg" },
    @{ Remote = "InCallNotification.ogg"; Local = "InCallNotification.ogg" },
    @{ Remote = "ChargingStarted.ogg"; Local = "ChargingStarted.ogg" },
    @{ Remote = "material/ogg/WirelessChargingStarted_48k.ogg"; Local = "WirelessChargingStarted_48k.ogg" },
    @{ Remote = "material/ogg/camera_click_48k.ogg"; Local = "camera_click_48k.ogg" },
    @{ Remote = "material/ogg/LowBattery_48k.ogg"; Local = "LowBattery_48k.ogg" }
)

foreach ($entry in $files) {
    $dest = Join-Path $soundsDir $entry.Local
    if (-not (Test-Path $dest) -or (Get-Item $dest).Length -lt 64) {
        $b64 = curl.exe -sL --max-time 15 "$aospBase/$($entry.Remote)?format=TEXT"
        if ($b64 -and -not $b64.StartsWith("<")) {
            $bytes = [Convert]::FromBase64String(($b64 -replace '\s', ''))
            [IO.File]::WriteAllBytes($dest, $bytes)
            Write-Host "Fetched $($entry.Local) ($($bytes.Length) bytes)"
        } else {
            Write-Warning "Failed fetching $($entry.Remote)"
        }
    }
}
