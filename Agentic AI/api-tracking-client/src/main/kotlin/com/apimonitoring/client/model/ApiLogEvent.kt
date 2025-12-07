package com.apimonitoring.client.model

import java.time.Instant

data class ApiLogEvent(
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

