package com.apimonitoring.collector.controller

import com.apimonitoring.collector.model.Incident
import com.apimonitoring.collector.service.IncidentService
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/incidents")
class IncidentController(
    private val incidentService: IncidentService
) {
    
    @PostMapping("/from-alert/{alertId}")
    fun createIncidentFromAlert(@PathVariable alertId: String): ResponseEntity<Incident> {
        val incident = incidentService.createIncidentFromAlert(alertId)
        return ResponseEntity.status(HttpStatus.CREATED).body(incident)
    }
    
    @GetMapping
    fun getIncidents(
        @RequestParam(required = false) serviceName: String?,
        @RequestParam(required = false) status: Incident.IncidentStatus?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<Page<Incident>> {
        val pageable: Pageable = PageRequest.of(page, size)
        val incidents = incidentService.findIncidents(serviceName, status, pageable)
        return ResponseEntity.ok(incidents)
    }
    
    @GetMapping("/{id}")
    fun getIncident(@PathVariable id: String): ResponseEntity<Incident> {
        val incident = incidentService.findIncidentById(id)
        return ResponseEntity.ok(incident)
    }
    
    @PostMapping("/{id}/resolve")
    fun resolveIncident(
        @PathVariable id: String,
        @RequestBody request: ResolveRequest,
        authentication: Authentication
    ): ResponseEntity<Incident> {
        return try {
            val incident = incidentService.resolveIncident(
                id = id,
                version = request.version,
                resolvedBy = authentication.name
            )
            ResponseEntity.ok(incident)
        } catch (e: org.springframework.web.server.ResponseStatusException) {
            if (e.statusCode == HttpStatus.CONFLICT) {
                ResponseEntity.status(HttpStatus.CONFLICT).build()
            } else {
                throw e
            }
        }
    }
    
    data class ResolveRequest(
        val version: Long
    )
}

