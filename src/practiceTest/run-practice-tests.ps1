param(
    [ValidateSet('JEI', 'EMI', 'Basic', 'Both', 'All')]
    [string]$Viewer = 'All'
)

$ErrorActionPreference = 'Stop'
$project = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$runId = 'verify-' + [Guid]::NewGuid().ToString('N')
$runRoot = Join-Path $project "build/practice-test/$runId"
$variants = switch ($Viewer) {
    'All' { @('JEI', 'EMI', 'Basic') }
    'Both' { @('JEI', 'EMI') }
    default { @($Viewer) }
}

Push-Location -LiteralPath $project
try {
    foreach ($name in $variants) {
        $clientDirectory = Join-Path $runRoot $name.ToLowerInvariant()
        $language = if ($name -eq 'Basic') { 'zh_cn' } else { 'en_us' }
        New-Item -ItemType Directory -Path $clientDirectory | Out-Null
        Set-Content -LiteralPath (Join-Path $clientDirectory 'options.txt') -Encoding ascii -Value @(
            'onboardAccessibility:false'
            "lang:$language"
            'pauseOnLostFocus:false'
            'guiScale:2'
        )
        $task = if ($name -eq 'EMI') { 'runClientEMI' } else { 'runClient' }
        $arguments = @("-PwcwtPracticeTest=$runId", $task)
        if ($name -eq 'Basic') {
            $arguments += '-PwcwtPracticeBasic'
        }
        & .\gradlew.bat @arguments
        $resultFile = Join-Path $clientDirectory 'practice-test-result.txt'
        if ($LASTEXITCODE -ne 0 -or !(Test-Path -LiteralPath $resultFile)) {
            throw "$name did not finish. See $clientDirectory/logs/latest.log"
        }
        $result = Get-Content -LiteralPath $resultFile
        if ($result -notmatch '^PASS ') {
            throw "$name failed. $result. See $clientDirectory/logs/latest.log"
        }
        Write-Host "$name $result"
    }
    Write-Host "Test worlds and logs: $runRoot"
} finally {
    Pop-Location
}
