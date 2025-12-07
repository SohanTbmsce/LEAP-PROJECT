package com.apimonitoring.collector.integration

import com.apimonitoring.collector.model.Alert
import com.apimonitoring.collector.model.ApiLog
import com.apimonitoring.collector.repository.LogsRepository
import com.apimonitoring.collector.service.LogsService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.MongoDBContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.Instant

@SpringBootTest
@Testcontainers
class LogsIntegrationTest {
    
    companion object {
        @Container
        val mongoDBContainer = MongoDBContainer("mongo:7.0")
            .withReuse(true)
        
        @JvmStatic
        @DynamicPropertySource
        fun configureProperties(registry: DynamicPropertyRegistry) {
            registry.add("LOGS_MONGODB_URI") { 
                mongoDBContainer.replicaSetUrl + "/api_logs"
            }
            registry.add("METADATA_MONGODB_URI") { 
                mongoDBContainer.replicaSetUrl + "/api_metadata"
            }
        }
    }
    
    @Autowired
    private lateinit var logsService: LogsService
    
    @Autowired
    private lateinit var logsRepository: LogsRepository
    
    @BeforeEach
    fun setUp() {
        // Clean up before each test
    }
    
    @Test
    fun `should save and retrieve logs`() {
        // Given
        val log = ApiLog(
            endpoint = "/api/test",
            method = "GET",
            requestSize = 100,
            responseSize = 200,
            status = 200,
            latency = 150,
            timestamp = Instant.now(),
            serviceName = "test-service"
        )
        
        // When
        val saved = logsService.saveLog(log)
        
        // Then
        assertNotNull(saved.id)
        assertEquals(log.endpoint, saved.endpoint)
        assertEquals(log.serviceName, saved.serviceName)
    }
    
    @Test
    fun `should create alert for slow request`() {
        // Given: A log with latency > 500ms
        val log = ApiLog(
            endpoint = "/api/slow",
            method = "GET",
            requestSize = 100,
            responseSize = 200,
            status = 200,
            latency = 600,
            timestamp = Instant.now(),
            serviceName = "test-service"
        )
        
        // When
        logsService.saveLog(log)
        
        // Then: Alert should be created
        val alerts = logsService.findAlerts(
            serviceName = "test-service",
            type = Alert.AlertType.SLOW_REQUEST,
            pageable = PageRequest.of(0, 10)
        )
        
        assertTrue(alerts.content.isNotEmpty())
        assertEquals(Alert.AlertType.SLOW_REQUEST, alerts.content.first().type)
    }
    
    @Test
    fun `should create alert for 5xx error`() {
        // Given: A log with 5xx status
        val log = ApiLog(
            endpoint = "/api/error",
            method = "GET",
            requestSize = 100,
            responseSize = 200,
            status = 500,
            latency = 100,
            timestamp = Instant.now(),
            serviceName = "test-service"
        )
        
        // When
        logsService.saveLog(log)
        
        // Then: Alert should be created
        val alerts = logsService.findAlerts(
            serviceName = "test-service",
            type = Alert.AlertType.ERROR_5XX,
            pageable = PageRequest.of(0, 10)
        )
        
        assertTrue(alerts.content.isNotEmpty())
        assertEquals(Alert.AlertType.ERROR_5XX, alerts.content.first().type)
    }
    
    @Test
    fun `should create alert for rate limit hit`() {
        // Given: A log with rate limit hit
        val log = ApiLog(
            endpoint = "/api/limited",
            method = "GET",
            requestSize = 100,
            responseSize = 200,
            status = 429,
            latency = 50,
            timestamp = Instant.now(),
            serviceName = "test-service",
            rateLimitHit = true
        )
        
        // When
        logsService.saveLog(log)
        
        // Then: Alert should be created
        val alerts = logsService.findAlerts(
            serviceName = "test-service",
            type = Alert.AlertType.RATE_LIMIT_HIT,
            pageable = PageRequest.of(0, 10)
        )
        
        assertTrue(alerts.content.isNotEmpty())
        assertEquals(Alert.AlertType.RATE_LIMIT_HIT, alerts.content.first().type)
    }
    
    @Test
    fun `should filter logs by service name`() {
        // Given: Multiple logs from different services
        logsService.saveLog(
            ApiLog(
                endpoint = "/api/test1",
                method = "GET",
                requestSize = 100,
                responseSize = 200,
                status = 200,
                latency = 100,
                timestamp = Instant.now(),
                serviceName = "service-a"
            )
        )
        logsService.saveLog(
            ApiLog(
                endpoint = "/api/test2",
                method = "GET",
                requestSize = 100,
                responseSize = 200,
                status = 200,
                latency = 100,
                timestamp = Instant.now(),
                serviceName = "service-b"
            )
        )
        
        // When: Filtering by service-a
        val logs = logsService.findLogs(
            serviceName = "service-a",
            pageable = PageRequest.of(0, 10)
        )
        
        // Then: Only service-a logs should be returned
        assertTrue(logs.content.isNotEmpty())
        assertTrue(logs.content.all { it.serviceName == "service-a" })
    }
}

