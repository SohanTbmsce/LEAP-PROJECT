package com.apimonitoring.collector.service

import com.apimonitoring.collector.model.Alert
import com.apimonitoring.collector.model.ApiLog
import com.apimonitoring.collector.repository.LogsRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class LogsService(
    private val logsRepository: LogsRepository,
    private val alertingService: AlertingService
) {
    
    fun saveLog(log: ApiLog): ApiLog {
        val saved = logsRepository.save(log)
        
        // Check alerting rules
        alertingService.checkAndCreateAlerts(saved)
        
        return saved
    }
    
    fun findLogs(
        serviceName: String? = null,
        endpoint: String? = null,
        status: Int? = null,
        slowOnly: Boolean = false,
        error5xxOnly: Boolean = false,
        rateLimitHitOnly: Boolean = false,
        startTime: Instant? = null,
        endTime: Instant? = null,
        pageable: Pageable
    ): Page<ApiLog> {
        return logsRepository.findLogs(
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
    }
    
    fun findAlertById(id: String): Alert? {
        return logsRepository.findAlertById(id)
    }
    
    fun findAlerts(
        serviceName: String? = null,
        type: Alert.AlertType? = null,
        resolved: Boolean? = null,
        pageable: Pageable
    ): Page<Alert> {
        return logsRepository.findAlerts(serviceName, type, resolved, pageable)
    }
}

