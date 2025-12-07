# API Monitoring & Observability Platform

A comprehensive API monitoring and observability platform built with Spring Boot (Kotlin) and Next.js. This platform provides automatic API call tracking, rate limiting, alerting, incident management, and a modern web dashboard.

## Architecture Overview

The platform consists of three main components:

1. **API Tracking Client Library** - A reusable Spring Boot library that automatically tracks API calls
2. **Central Collector Service** - A Spring Boot service that aggregates logs, manages alerts, and provides REST APIs
3. **Frontend Dashboard** - A Next.js + TypeScript web application for visualization and management

### Database Architecture

The Central Collector uses **dual MongoDB databases**:

- **Logs Database** (`api_logs`): Stores raw API logs and alerts
- **Metadata Database** (`api_metadata`): Stores service metadata and incident tracking

This separation allows for:
- Independent scaling of log storage vs metadata
- Different retention policies
- Optimized query performance

## Components

### 1. API Tracking Client Library

**Location**: `api-tracking-client/`

A Spring Boot auto-configuration library that can be integrated into any microservice.

#### Features

- **Automatic API Logging**: Intercepts all HTTP requests/responses and logs:
  - Endpoint, HTTP method
  - Request/response sizes
  - HTTP status code
  - Latency (milliseconds)
  - Timestamp
  - Service name
  - Rate limit hit flag

- **Token Bucket Rate Limiter**: 
  - Configurable per service (default: 100 req/sec)
  - Burst capacity support
  - Thread-safe implementation
  - Emits rate-limit-hit events when limits are exceeded

- **Asynchronous Log Sending**: Non-blocking log transmission to collector

#### Integration

Add to your `build.gradle.kts`:

```kotlin
dependencies {
    implementation(project(":api-tracking-client"))
}
```

Configure in `application.yml`:

```yaml
api:
  tracking:
    enabled: true
    collector-url: http://localhost:8080
    service-name: my-service
    rate-limit:
      enabled: true
      requests-per-second: 100
      burst-size: 200
```

#### Rate Limiter Design

The token bucket algorithm works as follows:

1. **Bucket Capacity**: Maximum number of tokens (burst size)
2. **Refill Rate**: Tokens added per millisecond (requestsPerSecond / 1000)
3. **Token Consumption**: Each request consumes one token
4. **Refill Process**: Tokens are refilled based on elapsed time since last refill

**Example**: With 100 req/sec and burst size 200:
- Initial tokens: 200
- Refill rate: 0.1 tokens/ms
- After 1 second of no requests: 200 tokens (capped)
- After consuming 200 tokens: 0 tokens, must wait for refill

### 2. Central Collector Service

**Location**: `central-collector/`

A Spring Boot service that receives, stores, and processes API logs.

#### Features

- **Dual MongoDB Configuration**: Separate databases for logs and metadata
- **REST APIs** with JWT authentication:
  - Log ingestion (`POST /api/logs`)
  - Log querying with filters (`GET /api/logs`)
  - Alert management (`GET /api/logs/alerts`)
  - Metrics summary (`GET /api/metrics/summary`)
  - Incident management (`GET/POST /api/incidents`)

- **Alerting Rules**:
  - **Slow Requests**: Latency > 500ms
  - **5xx Errors**: HTTP status >= 500
  - **Rate Limit Hits**: When `rateLimitHit` flag is true

- **Incident Management**:
  - Create incidents from alerts
  - Optimistic locking using `@Version` field
  - Conflict detection on concurrent updates
  - Status tracking (OPEN, IN_PROGRESS, RESOLVED, CLOSED)

#### Database Schemas

**Logs Database - `api_logs` collection**:
```kotlin
{
  id: String,
  endpoint: String,
  method: String,
  requestSize: Long,
  responseSize: Long,
  status: Int,
  latency: Long,
  timestamp: Instant,
  serviceName: String,
  rateLimitHit: Boolean
}
```

**Logs Database - `alerts` collection**:
```kotlin
{
  id: String,
  type: AlertType (SLOW_REQUEST, ERROR_5XX, RATE_LIMIT_HIT),
  serviceName: String,
  endpoint: String?,
  message: String,
  severity: AlertSeverity (LOW, MEDIUM, HIGH, CRITICAL),
  timestamp: Instant,
  resolved: Boolean,
  resolvedAt: Instant?
}
```

**Metadata Database - `incidents` collection**:
```kotlin
{
  id: String,
  version: Long,  // For optimistic locking
  alertId: String,
  serviceName: String,
  title: String,
  description: String,
  severity: String,
  status: IncidentStatus,
  createdAt: Instant,
  updatedAt: Instant,
  resolvedAt: Instant?,
  resolvedBy: String?
}
```

#### Optimistic Locking

The incident management uses MongoDB's `@Version` annotation for optimistic locking:

1. Each incident has a `version` field
2. On update, the system checks if the provided version matches the current version
3. If versions don't match, returns HTTP 409 Conflict
4. Frontend handles conflicts by refreshing and retrying

**Example Conflict Flow**:
```
User A reads incident (version=1)
User B reads incident (version=1)
User A resolves incident (version=1 → 2) ✓
User B tries to resolve (version=1, but current=2) ✗ → 409 Conflict
```

### 3. Frontend Dashboard

**Location**: `frontend/`

A Next.js 14 application with TypeScript.

#### Features

- **Authentication**: JWT-based login
- **Dashboard**: Metrics overview with widgets
- **Logs Explorer**: 
  - Filter by service, endpoint, status
  - Filter slow requests (>500ms)
  - Filter 5xx errors
  - Filter rate limit hits
  - Pagination support

- **Alerts Viewer**: 
  - View all alerts
  - Filter by type, service, resolution status
  - Create incidents from alerts

- **Incident Management**:
  - View all incidents
  - Resolve incidents with optimistic locking
  - Handle version conflicts gracefully

## Setup Instructions

### Prerequisites

- Java 17+
- Node.js 20+
- Docker and Docker Compose
- Gradle 8.5+

### Quick Start with Docker Compose

1. **Clone and navigate to the project**:
```bash
cd "F:\Agentic AI"
```

2. **Start all services**:
```bash
docker-compose up -d
```

This will start:
- MongoDB for logs (port 27017)
- MongoDB for metadata (port 27018)
- Central Collector (port 8080)
- Frontend (port 3000)

3. **Access the application**:
- Frontend: http://localhost:3000
- API: http://localhost:8080

**Default credentials**:
- Username: `admin`, Password: `admin123`
- Username: `user`, Password: `user123`

### Manual Setup

#### 1. Start MongoDB Instances

```bash
# MongoDB for logs
docker run -d -p 27017:27017 --name mongodb-logs mongo:7.0

# MongoDB for metadata
docker run -d -p 27018:27017 --name mongodb-metadata mongo:7.0
```

#### 2. Build and Run Central Collector

```bash
cd central-collector
./gradlew build
export LOGS_MONGODB_URI=mongodb://localhost:27017/api_logs
export METADATA_MONGODB_URI=mongodb://localhost:27018/api_metadata
./gradlew bootRun
```

#### 3. Build and Run Frontend

```bash
cd frontend
npm install
npm run dev
```

#### 4. Build API Tracking Client

```bash
cd api-tracking-client
./gradlew build
```

## Testing

### Unit Tests

**Rate Limiter Tests**:
```bash
cd api-tracking-client
./gradlew test --tests TokenBucketRateLimiterTest
```

### Integration Tests

**With Testcontainers**:
```bash
cd central-collector
./gradlew test --tests "*IntegrationTest"
```

The integration tests use Testcontainers to spin up MongoDB instances automatically.

### Load Testing

**Linux/Mac**:
```bash
chmod +x scripts/load-test.sh
./scripts/load-test.sh
```

**Windows (PowerShell)**:
```powershell
.\scripts\load-test.ps1
```

This generates 50 concurrent requests to test the system's performance.

### Seed Sample Data

**Linux/Mac**:
```bash
chmod +x scripts/seed-data.sh
./scripts/seed-data.sh
```

**Windows (PowerShell)**:
```powershell
# Use curl or Invoke-WebRequest to send sample data
```

## API Documentation

### Authentication

**Login**:
```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "admin123"
}

Response:
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

Use the token in subsequent requests:
```http
Authorization: Bearer <token>
```

### Logs API

**Create Log** (public endpoint):
```http
POST /api/logs
Content-Type: application/json

{
  "endpoint": "/api/users",
  "method": "GET",
  "requestSize": 100,
  "responseSize": 200,
  "status": 200,
  "latency": 150,
  "timestamp": "2024-01-01T12:00:00.000Z",
  "serviceName": "user-service",
  "rateLimitHit": false
}
```

**Query Logs**:
```http
GET /api/logs?serviceName=user-service&slowOnly=true&page=0&size=20
Authorization: Bearer <token>
```

### Metrics API

**Get Summary**:
```http
GET /api/metrics/summary?serviceName=user-service&startTime=2024-01-01T00:00:00Z&endTime=2024-01-01T23:59:59Z
Authorization: Bearer <token>
```

### Incidents API

**Resolve Incident** (with optimistic locking):
```http
POST /api/incidents/{id}/resolve
Authorization: Bearer <token>
Content-Type: application/json

{
  "version": 1
}

Response (on conflict):
HTTP 409 Conflict
```

## Configuration

### Central Collector

Environment variables:
- `LOGS_MONGODB_URI`: MongoDB connection string for logs (default: `mongodb://localhost:27017/api_logs`)
- `METADATA_MONGODB_URI`: MongoDB connection string for metadata (default: `mongodb://localhost:27018/api_metadata`)
- `JWT_SECRET`: Secret key for JWT tokens
- `JWT_EXPIRATION`: Token expiration in milliseconds (default: 86400000 = 24 hours)

### API Tracking Client

Configuration in `application.yml`:
```yaml
api:
  tracking:
    enabled: true
    collector-url: http://localhost:8080
    service-name: my-service
    rate-limit:
      enabled: true
      requests-per-second: 100
      burst-size: 200
```

## Project Structure

```
.
├── api-tracking-client/          # Reusable tracking library
│   ├── src/main/kotlin/
│   │   ├── config/              # Auto-configuration
│   │   ├── model/               # Data models
│   │   ├── ratelimit/           # Token bucket rate limiter
│   │   └── tracking/            # Interceptor and log sender
│   └── src/test/                # Unit tests
│
├── central-collector/            # Collector service
│   ├── src/main/kotlin/
│   │   ├── config/              # Dual MongoDB, Security
│   │   ├── controller/          # REST controllers
│   │   ├── model/               # Data models
│   │   ├── repository/          # MongoDB repositories
│   │   ├── security/            # JWT authentication
│   │   └── service/             # Business logic
│   └── src/test/                # Integration tests
│
├── frontend/                     # Next.js dashboard
│   ├── src/app/
│   │   ├── dashboard/           # Dashboard pages
│   │   ├── login/               # Login page
│   │   └── lib/                 # API client
│   └── public/                  # Static assets
│
├── scripts/                      # Utility scripts
│   ├── seed-data.sh             # Seed sample data
│   ├── load-test.sh             # Load testing (Linux/Mac)
│   └── load-test.ps1            # Load testing (Windows)
│
├── docker-compose.yml            # Docker orchestration
└── README.md                     # This file
```

## Troubleshooting

### MongoDB Connection Issues

Ensure MongoDB instances are running:
```bash
docker ps | grep mongo
```

Check connection strings in environment variables.

### Rate Limiter Not Working

1. Verify `api.tracking.enabled=true` in configuration
2. Check that the interceptor is registered (check logs)
3. Verify rate limit configuration values

### JWT Authentication Fails

1. Ensure JWT secret is set correctly
2. Check token expiration
3. Verify token is included in `Authorization` header

### Frontend Can't Connect to API

1. Check `NEXT_PUBLIC_API_URL` environment variable
2. Verify CORS settings (if needed)
3. Check browser console for errors

## Contributing

1. Follow Kotlin coding conventions
2. Write tests for new features
3. Update documentation
4. Ensure all tests pass before submitting

## License

This project is provided as-is for educational and demonstration purposes.

