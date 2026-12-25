param(
    [string]$ElasticUri = $env:ELASTIC_URI,
    [string]$Username = $env:ELASTIC_USERNAME,
    [string]$Password = $env:ELASTIC_PASSWORD,
    [string]$ApiKey = $env:ELASTIC_TOKEN
)

if ([string]::IsNullOrWhiteSpace($ElasticUri)) {
    $ElasticUri = "http://localhost:9200"
}
$ElasticUri = $ElasticUri.TrimEnd('/')

$headers = @{}
if (-not [string]::IsNullOrWhiteSpace($ApiKey)) {
    $headers["Authorization"] = "ApiKey $ApiKey"
} elseif (-not [string]::IsNullOrWhiteSpace($Username) -and -not [string]::IsNullOrWhiteSpace($Password)) {
    $pair = "${Username}:${Password}"
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($pair)
    $headers["Authorization"] = "Basic " + [Convert]::ToBase64String($bytes)
}

Write-Host "=== Elasticsearch Verification ($ElasticUri) ===" -ForegroundColor Cyan

try {
    $health = Invoke-RestMethod -Uri "$ElasticUri/_cluster/health" -Headers $headers -TimeoutSec 5
    Write-Host "Cluster Status : $($health.status) ($($health.cluster_name))"
} catch {
    Write-Warning "Elasticsearch is unreachable at $ElasticUri : $($_.Exception.Message)"
    exit 1
}

foreach ($idx in @("services", "audit")) {
    try {
        $countResp = Invoke-RestMethod -Uri "$ElasticUri/$idx/_count" -Headers $headers -TimeoutSec 5
        Write-Host ("Index '{0}' count : {1}" -f $idx, $countResp.count)
    } catch {
        Write-Warning "Failed to query index '$idx': $($_.Exception.Message)"
    }
}

Write-Host "`n=== Service Type Aggregations in 'services' ==="
$svcAggBody = @{
    size = 0
    aggs = @{
        by_status = @{ terms = @{ field = "status"; size = 10 } }
    }
} | ConvertTo-Json -Depth 5
try {
    $aggResp = Invoke-RestMethod -Method Post -Uri "$ElasticUri/services/_search" -Headers $headers -ContentType "application/json" -Body $svcAggBody
    $aggResp.aggregations.by_status.buckets | ForEach-Object { Write-Host ("  status={0} : {1}" -f $_.key, $_.doc_count) }
} catch {
    Write-Warning "Service aggregation failed: $($_.Exception.Message)"
}

Write-Host "`n=== Audit Type Aggregations in 'audit' ==="
$audAggBody = @{
    size = 0
    aggs = @{
        by_type = @{ terms = @{ field = "type"; size = 10 } }
    }
} | ConvertTo-Json -Depth 5
try {
    $audResp = Invoke-RestMethod -Method Post -Uri "$ElasticUri/audit/_search" -Headers $headers -ContentType "application/json" -Body $audAggBody
    $audResp.aggregations.by_type.buckets | ForEach-Object { Write-Host ("  type={0} : {1}" -f $_.key, $_.doc_count) }
} catch {
    Write-Warning "Audit aggregation failed: $($_.Exception.Message)"
}
