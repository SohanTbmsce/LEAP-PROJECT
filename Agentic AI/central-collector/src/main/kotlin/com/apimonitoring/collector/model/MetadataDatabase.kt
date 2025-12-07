package com.apimonitoring.collector.model

import org.springframework.data.annotation.Id
import org.springframework.data.annotation.Version
import org.springframework.data.mongodb.core.mapping.Document
import java.time.Instant

@Document(collection = "incidents")
data class Incident(
    @Id
    val id: String? = null,
    @Version
    val version: Long = 0,
    val alertId: String,
    val serviceName: String,
    val title: String,
    val description: String,
    val severity: String,
    val status: IncidentStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val resolvedAt: Instant? = null,
    val resolvedBy: String? = null
) {
    enum class IncidentStatus {
        OPEN,
        IN_PROGRESS,
        RESOLVED,
        CLOSED
    }
}

@Document(collection = "service_metadata")
data class ServiceMetadata(
    @Id
    val id: String? = null,
    val serviceName: String,
    val description: String? = null,
    val rateLimitConfig: RateLimitConfig? = null,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    data class RateLimitConfig(
        val requestsPerSecond: Int,
        val burstSize: Int
    )
}

