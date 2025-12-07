package com.apimonitoring.collector.service

import com.apimonitoring.collector.model.Alert
import com.apimonitoring.collector.model.ApiLog
import com.apimonitoring.collector.repository.LogsRepository
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class AlertingService(
    private val logsRepository: LogsRepository
) {
    
    fun checkAndCreateAlerts(log: ApiLog) {
        // Check for slow requests (>500ms)
        if (log.latency > 500) {
            createAlert(
                type = Alert.AlertType.SLOW_REQUEST,
                serviceName = log.serviceName,
                endpoint = log.endpoint,
                message = "Slow request detected: ${log.latency}ms for ${log.method} ${log.endpoint}",
                severity = determineSeverity(log.latency)
            )
        }
        
        // Check for 5xx errors
        if (log.status >= 500 && log.status < 600) {
            createAlert(
                type = Alert.AlertType.ERROR_5XX,
                serviceName = log.serviceName,
                endpoint = log.endpoint,
                message = "5xx error detected: ${log.status} for ${log.method} ${log.endpoint}",
                severity = Alert.AlertSeverity.HIGH
            )
        }
        
        // Check for rate limit hits
        if (log.rateLimitHit) {
            createAlert(
                type = Alert.AlertType.RATE_LIMIT_HIT,
                serviceName = log.serviceName,
                endpoint = log.endpoint,
                message = "Rate limit exceeded for service ${log.serviceName}",
                severity = Alert.AlertSeverity.MEDIUM
            )
        }
    }
    
    private fun createAlert(
        type: Alert.AlertType,
        serviceName: String,
        endpoint: String?,
        message: String,
        severity: Alert.AlertSeverity
    ) {
        val alert = Alert(
            type = type,
            serviceName = serviceName,
            endpoint = endpoint,
            message = message,
            severity = severity,
            timestamp = Instant.now(),
            resolved = false
        )
        
        logsRepository.saveAlert(alert)
    }
    
    private fun determineSeverity(latency: Long): Alert.AlertSeverity {
        return when {
            latency > 5000 -> Alert.AlertSeverity.CRITICAL
            latency > 2000 -> Alert.AlertSeverity.HIGH
            latency > 1000 -> Alert.AlertSeverity.MEDIUM
            else -> Alert.AlertSeverity.LOW
        }
    }
}

