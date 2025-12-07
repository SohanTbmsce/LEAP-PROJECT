package com.apimonitoring.collector.model

import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import java.time.Instant

@Document(collection = "api_logs")
data class ApiLog(
    @Id
    val id: String? = null,
    val endpoint: String,
    val method: String,
    val requestSize: Long,
    val responseSize: Long,
    val status: Int,
    val latency: Long, // milliseconds
    val timestamp: Instant,
    val serviceName: String,
    val rateLimitHit: Boolean = false
)

@Document(collection = "alerts")
data class Alert(
    @Id
    val id: String? = null,
    val type: AlertType,
    val serviceName: String,
    val endpoint: String? = null,
    val message: String,
    val severity: AlertSeverity,
    val timestamp: Instant,
    val resolved: Boolean = false,
    val resolvedAt: Instant? = null
) {
    enum class AlertType {
        SLOW_REQUEST,
        ERROR_5XX,
        RATE_LIMIT_HIT
    }
    
    enum class AlertSeverity {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }
}

