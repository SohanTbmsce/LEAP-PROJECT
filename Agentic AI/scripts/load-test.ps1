# PowerShell load test script for Windows
# Generates 50 concurrent writes to test the system

$COLLECTOR_URL = if ($env:COLLECTOR_URL) { $env:COLLECTOR_URL } else { "http://localhost:8080" }
$CONCURRENT_REQUESTS = 50
$TOTAL_REQUESTS = 500

Write-Host "Starting load test: $CONCURRENT_REQUESTS concurrent requests, $TOTAL_REQUESTS total requests"
Write-Host "Target: $COLLECTOR_URL/api/logs"

function Send-Log {
    param($Id)
    
    $service = "service-$($Id % 5)"
    $endpoint = "/api/endpoint-$($Id % 10)"
    $method = "GET"
    $status = 200 + (($Id % 4) * 100)
    $latency = 50 + ($Id % 1000)
    $requestSize = 100 + ($Id % 5000)
    $responseSize = 200 + ($Id % 10000)
    $timestamp = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ss.fffZ")
    
    $body = @{
        endpoint = $endpoint
        method = $method
        requestSize = $requestSize
        responseSize = $responseSize
        status = $status
        latency = $latency
        timestamp = $timestamp
        serviceName = $service
        rateLimitHit = $false
    } | ConvertTo-Json
    
    try {
        $response = Invoke-WebRequest -Uri "$COLLECTOR_URL/api/logs" `
            -Method POST `
            -ContentType "application/json" `
            -Body $body `
            -UseBasicParsing
        
        Write-Host "Request $Id : HTTP $($response.StatusCode) - Time: $($response.Headers.'X-Response-Time')"
    } catch {
        Write-Host "Request $Id : Error - $($_.Exception.Message)"
    }
}

# Run concurrent requests using jobs
$jobs = @()
$batchSize = $CONCURRENT_REQUESTS

for ($i = 1; $i -le $TOTAL_REQUESTS; $i += $batchSize) {
    $batch = $i..[Math]::Min($i + $batchSize - 1, $TOTAL_REQUESTS)
    
    foreach ($id in $batch) {
        $jobs += Start-Job -ScriptBlock ${function:Send-Log} -ArgumentList $id
    }
    
    # Wait for batch to complete
    $jobs | Wait-Job | Out-Null
    $jobs | Remove-Job
    $jobs = @()
    
    Write-Host "Completed batch: $i to $([Math]::Min($i + $batchSize - 1, $TOTAL_REQUESTS))"
}

Write-Host "Load test complete!"

