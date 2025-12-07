package com.apimonitoring.client.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "api.tracking")
data class TrackingClientProperties(
    val collectorUrl: String = "http://localhost:8080",
    val serviceName: String = "unknown-service",
    val rateLimit: RateLimitConfig = RateLimitConfig()
) {
    data class RateLimitConfig(
        val enabled: Boolean = true,
        val requestsPerSecond: Int = 100,
        val burstSize: Int = 200
    )
}

