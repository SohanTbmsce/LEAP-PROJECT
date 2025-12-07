#!/bin/bash

# Seed script to populate MongoDB with sample data
# This script generates sample API logs to test the monitoring platform

COLLECTOR_URL=${COLLECTOR_URL:-http://localhost:8080}

echo "Seeding sample data to $COLLECTOR_URL"

# Generate sample logs for different services
SERVICES=("user-service" "order-service" "payment-service" "inventory-service")
ENDPOINTS=("/api/users" "/api/orders" "/api/payments" "/api/products" "/api/health")
METHODS=("GET" "POST" "PUT" "DELETE")
STATUS_CODES=(200 200 200 201 400 404 500 503)

for i in {1..100}; do
  SERVICE=${SERVICES[$RANDOM % ${#SERVICES[@]}]}
  ENDPOINT=${ENDPOINTS[$RANDOM % ${#ENDPOINTS[@]}]}
  METHOD=${METHODS[$RANDOM % ${#METHODS[@]}]}
  STATUS=${STATUS_CODES[$RANDOM % ${#STATUS_CODES[@]}]}
  LATENCY=$((RANDOM % 2000 + 50))
  REQUEST_SIZE=$((RANDOM % 5000 + 100))
  RESPONSE_SIZE=$((RANDOM % 10000 + 200))
  RATE_LIMIT_HIT=false
  
  # Occasionally trigger rate limit
  if [ $((RANDOM % 20)) -eq 0 ]; then
    RATE_LIMIT_HIT=true
  fi
  
  TIMESTAMP=$(date -u +"%Y-%m-%dT%H:%M:%S.%3NZ")
  
  curl -X POST "$COLLECTOR_URL/api/logs" \
    -H "Content-Type: application/json" \
    -d "{
      \"endpoint\": \"$ENDPOINT\",
      \"method\": \"$METHOD\",
      \"requestSize\": $REQUEST_SIZE,
      \"responseSize\": $RESPONSE_SIZE,
      \"status\": $STATUS,
      \"latency\": $LATENCY,
      \"timestamp\": \"$TIMESTAMP\",
      \"serviceName\": \"$SERVICE\",
      \"rateLimitHit\": $RATE_LIMIT_HIT
    }" > /dev/null 2>&1
  
  if [ $((i % 10)) -eq 0 ]; then
    echo "Seeded $i logs..."
  fi
done

echo "Seeding complete! Generated 100 sample logs."

