package com.apimonitoring.collector.integration

import com.apimonitoring.collector.model.Alert
import com.apimonitoring.collector.model.Incident
import com.apimonitoring.collector.repository.MetadataRepository
import com.apimonitoring.collector.service.IncidentService
import com.apimonitoring.collector.service.LogsService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.web.server.ResponseStatusException
import org.testcontainers.containers.MongoDBContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.Instant

@SpringBootTest
@Testcontainers
class IncidentIntegrationTest {
    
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
    private lateinit var incidentService: IncidentService
    
    @Autowired
    private lateinit var logsService: LogsService
    
    @Autowired
    private lateinit var metadataRepository: MetadataRepository
    
    @Test
    fun `should create incident from alert`() {
        // Given: An alert
        val alert = logsService.findAlerts(pageable = PageRequest.of(0, 1))
            .content
            .firstOrNull()
            ?: run {
                // Create a log that generates an alert
                logsService.saveLog(
                    com.apimonitoring.collector.model.ApiLog(
                        endpoint = "/api/test",
                        method = "GET",
                        requestSize = 100,
                        responseSize = 200,
                        status = 500,
                        latency = 100,
                        timestamp = Instant.now(),
                        serviceName = "test-service"
                    )
                )
                logsService.findAlerts(pageable = PageRequest.of(0, 1)).content.first()
            }
        
        // When: Creating incident from alert
        val incident = incidentService.createIncidentFromAlert(alert.id!!)
        
        // Then: Incident should be created
        assertNotNull(incident.id)
        assertEquals(alert.id, incident.alertId)
        assertEquals(Incident.IncidentStatus.OPEN, incident.status)
    }
    
    @Test
    fun `should resolve incident with optimistic locking`() {
        // Given: An incident
        val incident = metadataRepository.saveIncident(
            Incident(
                alertId = "test-alert",
                serviceName = "test-service",
                title = "Test Incident",
                description = "Test Description",
                severity = "HIGH",
                status = Incident.IncidentStatus.OPEN,
                createdAt = Instant.now(),
                updatedAt = Instant.now()
            )
        )
        
        val initialVersion = incident.version
        
        // When: Resolving with correct version
        val resolved = incidentService.resolveIncident(
            id = incident.id!!,
            version = initialVersion,
            resolvedBy = "test-user"
        )
        
        // Then: Should be resolved
        assertEquals(Incident.IncidentStatus.RESOLVED, resolved.status)
        assertEquals(initialVersion + 1, resolved.version)
        assertNotNull(resolved.resolvedAt)
        assertEquals("test-user", resolved.resolvedBy)
    }
    
    @Test
    fun `should fail on version conflict`() {
        // Given: An incident
        val incident = metadataRepository.saveIncident(
            Incident(
                alertId = "test-alert",
                serviceName = "test-service",
                title = "Test Incident",
                description = "Test Description",
                severity = "HIGH",
                status = Incident.IncidentStatus.OPEN,
                createdAt = Instant.now(),
                updatedAt = Instant.now()
            )
        )
        
        // When: Trying to resolve with wrong version
        val exception = assertThrows(ResponseStatusException::class.java) {
            incidentService.resolveIncident(
                id = incident.id!!,
                version = incident.version + 1, // Wrong version
                resolvedBy = "test-user"
            )
        }
        
        // Then: Should throw conflict exception
        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
    }
}

