# Integration Guide: API Tracking Client

This guide explains how to integrate the API Tracking Client library into your Spring Boot microservices.

## Quick Start

### 1. Add Dependency

If using a multi-module Gradle project:

```kotlin
// settings.gradle.kts
include("api-tracking-client")
include("your-service")

// your-service/build.gradle.kts
dependencies {
    implementation(project(":api-tracking-client"))
    // ... other dependencies
}
```

If using as a published library:

```kotlin
dependencies {
    implementation("com.apimonitoring:api-tracking-client:1.0.0")
}
```

### 2. Configure Properties

Add to your `application.yml`:

```yaml
api:
  tracking:
    enabled: true
    collector-url: http://localhost:8080
    service-name: my-service-name
    rate-limit:
      enabled: true
      requests-per-second: 100
      burst-size: 200
```

### 3. Enable Auto-Configuration

The library uses Spring Boot auto-configuration. Ensure your main class is annotated:

```kotlin
@SpringBootApplication
class YourApplication

fun main(args: Array<String>) {
    runApplication<YourApplication>(*args)
}
```

The tracking interceptor will automatically be registered and start tracking all HTTP requests.

## Configuration Options

| Property | Description | Default |
|----------|-------------|---------|
| `api.tracking.enabled` | Enable/disable tracking | `true` |
| `api.tracking.collector-url` | URL of the central collector | `http://localhost:8080` |
| `api.tracking.service-name` | Name of your service | `${spring.application.name}` |
| `api.tracking.rate-limit.enabled` | Enable rate limiting | `true` |
| `api.tracking.rate-limit.requests-per-second` | Rate limit per second | `100` |
| `api.tracking.rate-limit.burst-size` | Burst capacity | `200` |

## What Gets Tracked

For every HTTP request, the following data is automatically captured:

- **Endpoint**: Request URI
- **Method**: HTTP method (GET, POST, etc.)
- **Request Size**: Size of request body in bytes
- **Response Size**: Size of response body in bytes
- **Status**: HTTP status code
- **Latency**: Request processing time in milliseconds
- **Timestamp**: When the request was processed
- **Service Name**: Your configured service name
- **Rate Limit Hit**: Whether the request hit the rate limit

## Rate Limiting

The token bucket rate limiter works as follows:

1. Each service has its own rate limit bucket
2. Requests consume tokens from the bucket
3. Tokens are refilled at the configured rate
4. When tokens are exhausted, requests return HTTP 429 (Too Many Requests)
5. Rate limit hits are automatically logged and sent to the collector

### Example: 100 req/sec with burst 200

- Initial capacity: 200 tokens
- Refill rate: 0.1 tokens per millisecond
- After 1 second idle: 200 tokens (capped)
- After consuming 200 requests: 0 tokens, must wait ~1 second for refill

## Excluding Paths

To exclude certain paths from tracking, configure the interceptor:

```kotlin
@Configuration
class TrackingConfig : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(apiTrackingInterceptor)
            .addPathPatterns("/**")
            .excludePathPatterns("/actuator/**", "/health", "/metrics")
    }
}
```

## Programmatic Rate Limit Configuration

You can configure rate limits per service programmatically:

```kotlin
@Autowired
lateinit var rateLimiter: TokenBucketRateLimiter

fun configureRateLimit() {
    rateLimiter.configureService("my-service", requestsPerSecond = 50, burstSize = 100)
}
```

## Error Handling

The library handles errors gracefully:

- If the collector is unavailable, logs are silently dropped (logged as warnings)
- Rate limiting failures don't crash your application
- All tracking is asynchronous and non-blocking

## Testing

When testing your service, you can disable tracking:

```yaml
# application-test.yml
api:
  tracking:
    enabled: false
```

Or mock the LogSender in your tests:

```kotlin
@MockBean
lateinit var logSender: LogSender
```

## Example Service

See `example-service/` for a complete working example.

## Troubleshooting

### Tracking Not Working

1. Check `api.tracking.enabled=true`
2. Verify collector URL is correct
3. Check application logs for errors
4. Ensure Spring Boot auto-configuration is enabled

### Rate Limiter Not Working

1. Verify `api.tracking.rate-limit.enabled=true`
2. Check rate limit configuration values
3. Ensure interceptor is registered (check startup logs)

### High Memory Usage

The library uses content caching wrappers. For large request/response bodies, consider:
- Excluding large file upload endpoints
- Adjusting Spring's content caching settings
- Using streaming for large payloads

