package com.apimonitoring.client.ratelimit

import com.apimonitoring.client.config.TrackingClientProperties
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.system.measureTimeMillis

class TokenBucketRateLimiterTest {
    
    private lateinit var rateLimiter: TokenBucketRateLimiter
    private lateinit var properties: TrackingClientProperties
    
    @BeforeEach
    fun setUp() {
        properties = TrackingClientProperties(
            serviceName = "test-service",
            rateLimit = TrackingClientProperties.RateLimitConfig(
                enabled = true,
                requestsPerSecond = 10,
                burstSize = 20
            )
        )
        rateLimiter = TokenBucketRateLimiter(properties)
    }
    
    @Test
    fun `should allow requests within rate limit`() {
        // Given: 10 req/sec, burst 20
        // When: Making 15 requests immediately
        val allowed = (1..15).count { rateLimiter.tryAcquire() }
        
        // Then: Should allow at least burst size
        assertTrue(allowed >= 15, "Should allow at least 15 requests (within burst)")
    }
    
    @Test
    fun `should reject requests exceeding rate limit`() {
        // Given: 10 req/sec, burst 20
        // When: Making 25 requests immediately
        val allowed = (1..25).count { rateLimiter.tryAcquire() }
        
        // Then: Should only allow up to burst size
        assertTrue(allowed <= 20, "Should not exceed burst size of 20")
    }
    
    @Test
    fun `should refill tokens over time`() {
        // Given: 10 req/sec, burst 20
        // When: Consuming all tokens, then waiting
        repeat(20) { rateLimiter.tryAcquire() }
        
        // Initially should be exhausted
        assertFalse(rateLimiter.tryAcquire(), "Should be exhausted after consuming burst")
        
        // Wait for refill (100ms should give ~1 token at 10 req/sec)
        Thread.sleep(150)
        
        // Then: Should have refilled some tokens
        assertTrue(rateLimiter.tryAcquire(), "Should have refilled tokens after waiting")
    }
    
    @Test
    fun `should respect rate limit over time period`() {
        // Given: 10 req/sec
        // When: Making requests over 1 second
        val startTime = System.currentTimeMillis()
        var allowed = 0
        var denied = 0
        
        while (System.currentTimeMillis() - startTime < 1100) {
            if (rateLimiter.tryAcquire()) {
                allowed++
            } else {
                denied++
            }
            Thread.sleep(10) // Small delay to allow refill
        }
        
        // Then: Should allow approximately 10 requests per second
        assertTrue(allowed >= 8 && allowed <= 15, "Should allow approximately 10 req/sec, got $allowed")
    }
    
    @Test
    fun `should handle multiple services independently`() {
        // Given: Two different services
        // When: Configuring different limits
        rateLimiter.configureService("service-a", 5, 10)
        rateLimiter.configureService("service-b", 20, 40)
        
        // Then: Each service should have its own bucket
        val serviceAAllowed = (1..15).count { rateLimiter.tryAcquire("service-a") }
        val serviceBAllowed = (1..45).count { rateLimiter.tryAcquire("service-b") }
        
        assertTrue(serviceAAllowed <= 10, "Service A should respect its burst limit")
        assertTrue(serviceBAllowed >= 40, "Service B should allow its burst limit")
    }
    
    @Test
    fun `should allow all requests when rate limiting is disabled`() {
        // Given: Rate limiting disabled
        val disabledProperties = TrackingClientProperties(
            serviceName = "test-service",
            rateLimit = TrackingClientProperties.RateLimitConfig(
                enabled = false,
                requestsPerSecond = 1,
                burstSize = 1
            )
        )
        val disabledLimiter = TokenBucketRateLimiter(disabledProperties)
        
        // When: Making many requests
        val allowed = (1..100).count { disabledLimiter.tryAcquire() }
        
        // Then: All should be allowed
        assertEquals(100, allowed, "Should allow all requests when disabled")
    }
}

