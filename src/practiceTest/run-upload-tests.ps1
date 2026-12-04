param(
    [ValidateSet('Both', 'Dedicated', 'SinglePlayer')]
    [string]$Mode = 'Both',
    [ValidateSet('JEI', 'EMI')]
    [string]$Viewer = 'JEI'
)

$ErrorActionPreference = 'Stop'
$project = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$modes = if ($Mode -eq 'Both') { @('SinglePlayer', 'Dedicated') } else { @($Mode) }
$failures = @()

Push-Location -LiteralPath $project
try {
    foreach ($variant in $modes) {
        $id = 'verify-' + [Guid]::NewGuid().ToString('N')
        $root = Join-Path $project "build/upload-test/$id"
        $client = Join-Path $root 'client'
        $server = Join-Path $root 'server'
        $port = 0
        $job = $null
        New-Item -ItemType Directory -Path $client | Out-Null
        Set-Content -LiteralPath (Join-Path $client 'options.txt') -Encoding ascii -Value @(
            'onboardAccessibility:false'
            'lang:zh_cn'
            'pauseOnLostFocus:false'
            'guiScale:2'
        )
        try {
            if ($variant -eq 'Dedicated') {
                $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
                $listener.Start()
                $port = $listener.LocalEndpoint.Port
                $listener.Stop()
                New-Item -ItemType Directory -Path $server | Out-Null
                Set-Content -LiteralPath (Join-Path $server 'eula.txt') -Encoding ascii -Value 'eula=true'
                Set-Content -LiteralPath (Join-Path $server 'server.properties') -Encoding ascii -Value @(
                    'server-ip=127.0.0.1'
                    "server-port=$port"
                    'online-mode=false'
                    'allow-flight=true'
                    'view-distance=4'
                    'simulation-distance=5'
                    'level-type=minecraft:flat'
                )
                $serverLog = Join-Path $root 'server-gradle.log'
                $job = Start-Job -ArgumentList $project, $id, $port, $serverLog -ScriptBlock {
                    param($repo, $runId, $runPort, $output)
                    Set-Location -LiteralPath $repo
                    & .\gradlew.bat --offline "-PwcwtUploadTest=$runId" "-PwcwtUploadTestPort=$runPort" runServer *> $output
                    if ($LASTEXITCODE -ne 0) { throw "runServer exited with $LASTEXITCODE. See $output" }
                }
                $deadline = (Get-Date).AddMinutes(4)
                do {
                    if ($job.State -ne 'Running' -or (Get-Date) -gt $deadline) {
                        throw "Dedicated server did not finish starting. See $serverLog"
                    }
                    Start-Sleep -Seconds 1
                } until ((Test-Path -LiteralPath $serverLog) -and
                    (Select-String -LiteralPath $serverLog -Pattern 'Done \([0-9.]+s\)!' -Quiet))
            }

            $clientTask = if ($Viewer -eq 'EMI') { 'runClientEMI' } else { 'runClient' }
            & .\gradlew.bat --offline "-PwcwtUploadTest=$id" "-PwcwtUploadTestPort=$port" $clientTask
            $resultFile = Join-Path $client 'upload-test-result.txt'
            if ($LASTEXITCODE -ne 0 -or !(Test-Path -LiteralPath $resultFile)) {
                throw "Client did not finish. See $client/logs/latest.log"
            }
            $result = Get-Content -LiteralPath $resultFile
            Write-Host "$variant $Viewer $result ($root)"
            if ($result -notmatch '^PASS ') {
                $failures += "$variant $result"
            } else {
                $inventoryLog = if ($port) { "$server/logs/latest.log" } else { "$client/logs/latest.log" }
                if (!(Select-String -LiteralPath $inventoryLog -Pattern 'provider inventory contains 2 encoded patterns' -Quiet)) {
                    $failures += "$variant missing server-side inventory confirmation"
                }
                if (!(Select-String -LiteralPath $inventoryLog -Pattern 'status=AMBIGUOUS' -Quiet)) {
                    $failures += "$variant missing server-side confirmation that ambiguous upload was blocked"
                }
            }
        } finally {
            if ($job) {
                New-Item -ItemType File -Path (Join-Path $server 'stop-upload-test') | Out-Null
                if (!(Wait-Job -Job $job -Timeout 45)) { Stop-Job -Job $job }
                try { Receive-Job -Job $job } finally { Remove-Job -Job $job }
            }
        }
    }
    if ($failures) { throw ($failures -join [Environment]::NewLine) }
} finally {
    Pop-Location
}
