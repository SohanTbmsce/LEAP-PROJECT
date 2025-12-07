package com.apimonitoring.collector.service

import com.apimonitoring.collector.model.Alert
import com.apimonitoring.collector.model.Incident
import com.apimonitoring.collector.repository.MetadataRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

@Service
class IncidentService(
    private val metadataRepository: MetadataRepository,
    private val logsService: LogsService
) {
    
    fun createIncidentFromAlert(alertId: String): Incident {
        val alert = logsService.findAlertById(alertId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Alert not found")
        
        val incident = Incident(
            alertId = alertId,
            serviceName = alert.serviceName,
            title = "${alert.type} - ${alert.serviceName}",
            description = alert.message,
            severity = alert.severity.name,
            status = Incident.IncidentStatus.OPEN,
            createdAt = Instant.now(),
            updatedAt = Instant.now()
        )
        
        return metadataRepository.saveIncident(incident)
    }
    
    fun findIncidents(
        serviceName: String? = null,
        status: Incident.IncidentStatus? = null,
        pageable: Pageable
    ): Page<Incident> {
        return metadataRepository.findIncidents(serviceName, status, pageable)
    }
    
    fun findIncidentById(id: String): Incident {
        return metadataRepository.findIncidentById(id)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Incident not found")
    }
    
    fun resolveIncident(id: String, version: Long, resolvedBy: String): Incident {
        return try {
            metadataRepository.updateIncidentWithOptimisticLock(id, version) { incident ->
                incident.copy(
                    status = Incident.IncidentStatus.RESOLVED,
                    resolvedAt = Instant.now(),
                    resolvedBy = resolvedBy
                )
            } ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Incident not found")
        } catch (e: MetadataRepository.OptimisticLockingException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Version conflict: ${e.message}")
        }
    }
}

