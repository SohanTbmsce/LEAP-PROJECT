package com.apimonitoring.collector.controller

import com.apimonitoring.collector.model.Alert
import com.apimonitoring.collector.model.ApiLog
import com.apimonitoring.collector.service.LogsService
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.Instant

@RestController
@RequestMapping("/api/logs")
class LogsController(
    private val logsService: LogsService
) {
    
    @PostMapping
    fun createLog(@RequestBody log: ApiLog): ResponseEntity<ApiLog> {
        val saved = logsService.saveLog(log)
        return ResponseEntity.status(HttpStatus.CREATED).body(saved)
    }
    
    @GetMapping
    fun getLogs(
        @RequestParam(required = false) serviceName: String?,
        @RequestParam(required = false) endpoint: String?,
        @RequestParam(required = false) status: Int?,
        @RequestParam(required = false, defaultValue = "false") slowOnly: Boolean,
        @RequestParam(required = false, defaultValue = "false") error5xxOnly: Boolean,
        @RequestParam(required = false, defaultValue = "false") rateLimitHitOnly: Boolean,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) startTime: Instant?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) endTime: Instant?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<Page<ApiLog>> {
        val pageable: Pageable = PageRequest.of(page, size)
        val logs = logsService.findLogs(
            serviceName = serviceName,
            endpoint = endpoint,
            status = status,
            slowOnly = slowOnly,
            error5xxOnly = error5xxOnly,
            rateLimitHitOnly = rateLimitHitOnly,
            startTime = startTime,
            endTime = endTime,
            pageable = pageable
        )
        return ResponseEntity.ok(logs)
    }
    
    @GetMapping("/alerts")
    fun getAlerts(
        @RequestParam(required = false) serviceName: String?,
        @RequestParam(required = false) type: Alert.AlertType?,
        @RequestParam(required = false) resolved: Boolean?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<Page<Alert>> {
        val pageable: Pageable = PageRequest.of(page, size)
        val alerts = logsService.findAlerts(serviceName, type, resolved, pageable)
        return ResponseEntity.ok(alerts)
    }
}

