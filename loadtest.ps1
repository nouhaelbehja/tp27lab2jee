# Usage : .\loadtest.ps1 -BookId 1 -Requests 50
param(
    [Parameter(Mandatory = $true)][int]$BookId,
    [int]$Requests = 50,
    [int[]]$Ports = @(8081, 8083, 8084)
)

Write-Host "== Load test =="
Write-Host "BookId=$BookId Requests=$Requests Ports=$($Ports -join ',')"

# HttpClient asynchrone : les requêtes partent vraiment ensemble
# (Start-Job lancerait un processus PowerShell par requête).
Add-Type -AssemblyName System.Net.Http
[System.Net.ServicePointManager]::DefaultConnectionLimit = 200
$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromSeconds(60)

$calls = foreach ($i in 1..$Requests) {
    $port = $Ports[$i % $Ports.Count]
    [PSCustomObject]@{
        Port = $port
        Task = $client.PostAsync("http://localhost:$port/api/books/$BookId/borrow", $null)
    }
}

$results = foreach ($call in $calls) {
    try {
        $response = $call.Task.GetAwaiter().GetResult()
        $body = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        [PSCustomObject]@{ Port = $call.Port; Status = [int]$response.StatusCode; Body = $body }
    } catch {
        [PSCustomObject]@{ Port = $call.Port; Status = -1; Body = $_.Exception.Message }
    }
}
$client.Dispose()

$success  = @($results | Where-Object { $_.Status -eq 200 })
$conflict = @($results | Where-Object { $_.Status -eq 409 })
$other    = $Requests - $success.Count - $conflict.Count

Write-Host ""
Write-Host "== Resultats =="
Write-Host "Success (200):  $($success.Count)"
Write-Host "Conflict (409): $($conflict.Count)"
Write-Host "Other:          $other"
foreach ($port in $Ports) {
    Write-Host "Instance $port : $(@($success | Where-Object { $_.Port -eq $port }).Count) succes"
}
Write-Host "Prix fallback : $(@($success | Where-Object { $_.Body -like '*FALLBACK*' }).Count)"
