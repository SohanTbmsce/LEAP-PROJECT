package com.apimonitoring.client.ratelimit

import com.apimonitoring.client.config.TrackingClientProperties
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min

/**
 * Token bucket rate limiter implementation.
 * Each service can have its own rate limit configuration.
 */
class TokenBucketRateLimiter(
    private val properties: TrackingClientProperties
) {
    private val buckets = ConcurrentHashMap<String, TokenBucket>()
    
    data class TokenBucket(
        val capacity: Long,
        val refillRate: Double, // tokens per millisecond
        var tokens: AtomicLong,
        var lastRefill: AtomicLong
    )
    
    init {
        if (properties.rateLimit.enabled) {
            val defaultBucket = createBucket(
                properties.rateLimit.requestsPerSecond,
                properties.rateLimit.burstSize
            )
            buckets[properties.serviceName] = defaultBucket
        }
    }
    
    /**
     * Try to acquire a token for the given service.
     * @return true if token was acquired, false if rate limit exceeded
     */
    fun tryAcquire(serviceName: String = properties.serviceName): Boolean {
        if (!properties.rateLimit.enabled) {
            return true
        }
        
        val bucket = buckets.getOrPut(serviceName) {
            createBucket(
                properties.rateLimit.requestsPerSecond,
                properties.rateLimit.burstSize
            )
        }
        
        val now = System.currentTimeMillis()
        val lastRefillTime = bucket.lastRefill.get()
        val elapsed = now - lastRefillTime
        
        // Refill tokens based on elapsed time
        if (elapsed > 0) {
            val tokensToAdd = (elapsed * bucket.refillRate).toLong()
            val currentTokens = bucket.tokens.get()
            val newTokens = min(bucket.capacity, currentTokens + tokensToAdd)
            bucket.tokens.set(newTokens)
            bucket.lastRefill.set(now)
        }
        
        // Try to consume a token
        val currentTokens = bucket.tokens.get()
        if (currentTokens > 0) {
            bucket.tokens.decrementAndGet()
            return true
        }
        
        return false
    }
    
    /**
     * Configure rate limit for a specific service
     */
    fun configureService(serviceName: String, requestsPerSecond: Int, burstSize: Int) {
        buckets[serviceName] = createBucket(requestsPerSecond, burstSize)
    }
    
    private fun createBucket(requestsPerSecond: Int, burstSize: Int): TokenBucket {
        val capacity = burstSize.toLong()
        val refillRate = requestsPerSecond / 1000.0 // tokens per millisecond
        val now = System.currentTimeMillis()
        
        return TokenBucket(
            capacity = capacity,
            refillRate = refillRate,
            tokens = AtomicLong(capacity),
            lastRefill = AtomicLong(now)
        )
    }
}

