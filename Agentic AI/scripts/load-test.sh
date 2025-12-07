#!/bin/bash

# Load test script - generates 50 concurrent writes to test the system
# This simulates high load on the collector service

COLLECTOR_URL=${COLLECTOR_URL:-http://localhost:8080}
CONCURRENT_REQUESTS=50
TOTAL_REQUESTS=500

echo "Starting load test: $CONCURRENT_REQUESTS concurrent requests, $TOTAL_REQUESTS total requests"
echo "Target: $COLLECTOR_URL/api/logs"

# Function to send a single log request
send_log() {
  local id=$1
  local service="service-$((id % 5))"
  local endpoint="/api/endpoint-$((id % 10))"
  local method="GET"
  local status=$((200 + (id % 4) * 100))
  local latency=$((50 + (id % 1000)))
  local request_size=$((100 + (id % 5000)))
  local response_size=$((200 + (id % 10000)))
  local timestamp=$(date -u +"%Y-%m-%dT%H:%M:%S.%3NZ")
  
  curl -X POST "$COLLECTOR_URL/api/logs" \
    -H "Content-Type: application/json" \
    -d "{
      \"endpoint\": \"$endpoint\",
      \"method\": \"$method\",
      \"requestSize\": $request_size,
      \"responseSize\": $response_size,
      \"status\": $status,
      \"latency\": $latency,
      \"timestamp\": \"$timestamp\",
      \"serviceName\": \"$service\",
      \"rateLimitHit\": false
    }" \
    -w "\nRequest $id: HTTP %{http_code} - Time: %{time_total}s\n" \
    -s -o /dev/null
}

# Export function for parallel execution
export -f send_log
export COLLECTOR_URL

# Run concurrent requests
echo "Starting concurrent requests..."
seq 1 $TOTAL_REQUESTS | xargs -n 1 -P $CONCURRENT_REQUESTS -I {} bash -c 'send_log {}'

echo "Load test complete!"

