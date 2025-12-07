# Quick Start Guide

## Prerequisites

Before running the project, ensure you have:

- **Docker** and **Docker Compose** installed
- OR **Java 17+**, **Node.js 20+**, and **MongoDB** installed for manual setup

## Option 1: Docker Compose (Recommended - Easiest)

This is the simplest way to run the entire platform.

### Step 1: Start All Services

Open a terminal in the project root directory and run:

```bash
docker-compose up -d
```

This will start:
- MongoDB for logs (port 27017)
- MongoDB for metadata (port 27018)
- Central Collector Service (port 8080)
- Frontend Dashboard (port 3000)

### Step 2: Wait for Services to Start

Wait about 30-60 seconds for all services to initialize. Check status:

```bash
docker-compose ps
```

All services should show "Up" status.

### Step 3: Access the Application

- **Frontend Dashboard**: http://localhost:3000
- **API Endpoint**: http://localhost:8080

### Step 4: Login

Use these default credentials:
- **Username**: `admin`
- **Password**: `admin123`

OR

- **Username**: `user`
- **Password**: `user123`

### Step 5: (Optional) Seed Sample Data

To populate the system with sample logs:

**Linux/Mac:**
```bash
chmod +x scripts/seed-data.sh
./scripts/seed-data.sh
```

**Windows (PowerShell):**
```powershell
# You can use curl or create a PowerShell version
$url = "http://localhost:8080/api/logs"
# Send sample requests...
```

### Step 6: (Optional) Run Load Test

To test the system with concurrent requests:

**Linux/Mac:**
```bash
chmod +x scripts/load-test.sh
./scripts/load-test.sh
```

**Windows (PowerShell):**
```powershell
.\scripts\load-test.ps1
```

### Stop Services

To stop all services:

```bash
docker-compose down
```

To stop and remove all data:

```bash
docker-compose down -v
```

---

## Option 2: Manual Setup

If you prefer to run services individually without Docker.

### Step 1: Start MongoDB Instances

**Option A: Using Docker (Easiest)**
```bash
# MongoDB for logs
docker run -d -p 27017:27017 --name mongodb-logs mongo:7.0

# MongoDB for metadata
docker run -d -p 27018:27017 --name mongodb-metadata mongo:7.0
```

**Option B: Install MongoDB Locally**
- Install MongoDB 7.0
- Start two instances on ports 27017 and 27018
- Or use different databases on the same instance

### Step 2: Build and Run Central Collector

```bash
cd central-collector

# Build the project
./gradlew build

# Set environment variables
export LOGS_MONGODB_URI=mongodb://localhost:27017/api_logs
export METADATA_MONGODB_URI=mongodb://localhost:27018/api_metadata

# Run the service
./gradlew bootRun
```

**Windows:**
```powershell
cd central-collector
.\gradlew.bat build
$env:LOGS_MONGODB_URI="mongodb://localhost:27017/api_logs"
$env:METADATA_MONGODB_URI="mongodb://localhost:27018/api_metadata"
.\gradlew.bat bootRun
```

The collector will start on http://localhost:8080

### Step 3: Build and Run Frontend

Open a new terminal:

```bash
cd frontend

# Install dependencies
npm install

# Run development server
npm run dev
```

The frontend will start on http://localhost:3000

### Step 4: Access the Application

- **Frontend**: http://localhost:3000
- **API**: http://localhost:8080

Login with the same credentials as above.

---

## Option 3: Run Example Service (Optional)

To see the tracking client in action:

### Step 1: Build the Tracking Client

```bash
cd api-tracking-client
./gradlew build publishToMavenLocal
```

### Step 2: Run Example Service

```bash
cd example-service

# Make sure central-collector is running first!

# Build and run
./gradlew build bootRun
```

The example service will start on http://localhost:8081

### Step 3: Test the Example Service

```bash
# Make some requests
curl http://localhost:8081/api/hello
curl http://localhost:8081/api/slow
curl http://localhost:8081/api/data -X POST -H "Content-Type: application/json" -d '{"test":"data"}'
```

Check the dashboard at http://localhost:3000 to see the logs appear!

---

## Verifying Everything Works

### 1. Check API Health

```bash
curl http://localhost:8080/api/auth/login \
  -X POST \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

You should receive a JWT token in response.

### 2. Send a Test Log

```bash
curl http://localhost:8080/api/logs \
  -X POST \
  -H "Content-Type: application/json" \
  -d '{
    "endpoint": "/api/test",
    "method": "GET",
    "requestSize": 100,
    "responseSize": 200,
    "status": 200,
    "latency": 150,
    "timestamp": "2024-01-01T12:00:00.000Z",
    "serviceName": "test-service",
    "rateLimitHit": false
  }'
```

### 3. Check Dashboard

1. Go to http://localhost:3000
2. Login with admin/admin123
3. Navigate to "Logs" - you should see the test log
4. Check "Dashboard" - metrics should appear

---

## Troubleshooting

### Port Already in Use

If you get port conflicts:

```bash
# Check what's using the port
# Linux/Mac:
lsof -i :8080
lsof -i :3000

# Windows:
netstat -ano | findstr :8080
netstat -ano | findstr :3000
```

Change ports in:
- `docker-compose.yml` for Docker setup
- `application.yml` for manual setup

### MongoDB Connection Issues

**Docker:**
```bash
# Check MongoDB containers
docker ps | grep mongo

# Check logs
docker logs mongodb-logs
docker logs mongodb-metadata
```

**Manual:**
- Verify MongoDB is running: `mongosh` or `mongo`
- Check connection strings in environment variables
- Ensure ports 27017 and 27018 are accessible

### Frontend Can't Connect to API

1. Check `NEXT_PUBLIC_API_URL` in `frontend/.env.local` or `next.config.js`
2. Verify the collector is running on port 8080
3. Check browser console for CORS errors
4. Ensure you're using `http://localhost:8080` (not `http://127.0.0.1:8080`)

### Services Not Starting

**Docker:**
```bash
# View logs
docker-compose logs central-collector
docker-compose logs frontend

# Restart services
docker-compose restart
```

**Manual:**
- Check Java version: `java -version` (should be 17+)
- Check Node version: `node -v` (should be 20+)
- Review application logs in the console

### Rate Limiter Not Working

1. Verify `api.tracking.enabled=true` in configuration
2. Check application logs for interceptor registration
3. Test with rapid requests to trigger rate limit

---

## Next Steps

1. **Explore the Dashboard**: Navigate through logs, alerts, and incidents
2. **Integrate Tracking Client**: Add the tracking client to your own services
3. **Configure Alerts**: Adjust alerting thresholds in the collector
4. **Customize**: Modify rate limits, add custom filters, etc.

For detailed documentation, see [README.md](README.md) and [INTEGRATION_GUIDE.md](INTEGRATION_GUIDE.md).

