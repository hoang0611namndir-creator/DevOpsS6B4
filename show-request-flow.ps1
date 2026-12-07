# Show one transfer request flowing through transaction-service and account-service,
# merged from both containers' logs and sorted by time.
# Usage:  .\show-request-flow.ps1 <requestId or its first characters>
param([Parameter(Mandatory = $true)][string]$RequestId)

$lines = docker compose logs --no-color transaction-service account-service 2>$null |
    Select-String -SimpleMatch $RequestId

$seq = 0
$lines | ForEach-Object {
    # "service | 2026-12-07T20:00:59.232Z  INFO 1 --- [app] [thread] logger : [id] message"
    if ($_.Line -match '^(?<svc>[\w-]+)\s+\|\s+(?<ts>\S+)\s+\w+\s+.*?:\s+\[[\w-]+\]\s+(?<msg>.*)$') {
        [pscustomobject]@{
            Seq     = $seq++          # keeps the original order of lines with the same timestamp
            Time    = $Matches.ts.Substring(11, 12)
            Service = $Matches.svc
            Message = $Matches.msg
        }
    }
} | Sort-Object Time, Seq | Format-Table Time, Service, Message -AutoSize -Wrap
