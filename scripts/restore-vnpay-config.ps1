$ErrorActionPreference = 'Stop'
$clinicRoot = Split-Path -Parent $PSScriptRoot
$clinicOriginalPath = 'services/appointment-service/src/main/resources/application.properties'
$clinicRevision = git -C $clinicRoot log -1 --diff-filter=AM --format=%H -- $clinicOriginalPath
if (!$clinicRevision) { throw 'Previous VNPay configuration was not found in Git history.' }
$clinicOriginal = git -C $clinicRoot show "${clinicRevision}:$clinicOriginalPath"
if ($LASTEXITCODE -ne 0) { throw 'Could not read previous configuration.' }
$clinicValues = @{}
foreach ($clinicLine in $clinicOriginal) {
    if ($clinicLine -match '^\s*vnpay\.(tmnCode|hashSecret)\s*=\s*(.+?)\s*$') {
        $clinicValues[$Matches[1]] = $Matches[2]
    }
}
if (!$clinicValues['tmnCode'] -or !$clinicValues['hashSecret']) {
    throw 'Merchant code or signing key is missing in previous configuration.'
}
$clinicLocalDirectory = Join-Path $clinicRoot '.local'
[System.IO.Directory]::CreateDirectory($clinicLocalDirectory) | Out-Null
$clinicOutput = New-Object 'System.Collections.Generic.List[string]'
$clinicOutput.Add('VNPAY_TMN_CODE=' + $clinicValues['tmnCode'])
$clinicOutput.Add('VNPAY_HASH_SECRET=' + $clinicValues['hashSecret'])
[System.IO.File]::WriteAllLines((Join-Path $clinicLocalDirectory 'vnpay.properties'), $clinicOutput, (New-Object System.Text.UTF8Encoding($false)))
Write-Output 'Recovered VNPay configuration into .local/vnpay.properties (Git ignored).'
