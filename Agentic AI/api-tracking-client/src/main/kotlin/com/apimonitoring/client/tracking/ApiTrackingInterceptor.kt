package com.apimonitoring.client.tracking

import com.apimonitoring.client.config.TrackingClientProperties
import com.apimonitoring.client.model.ApiLogEvent
import com.apimonitoring.client.ratelimit.TokenBucketRateLimiter
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.MediaType
import org.springframework.web.servlet.HandlerInterceptor
import org.springframework.web.util.ContentCachingRequestWrapper
import org.springframework.web.util.ContentCachingResponseWrapper
import java.time.Instant

class ApiTrackingInterceptor(
    private val properties: TrackingClientProperties,
    private val rateLimiter: TokenBucketRateLimiter,
    private val logSender: LogSender
) : HandlerInterceptor {
    
    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        val startTime = System.currentTimeMillis()
        request.setAttribute("startTime", startTime)
        
        // Check rate limit
        val rateLimitHit = !rateLimiter.tryAcquire(properties.serviceName)
        request.setAttribute("rateLimitHit", rateLimitHit)
        
        if (rateLimitHit) {
            response.status = HttpServletResponse.SC_TOO_MANY_REQUESTS
        }
        
        return !rateLimitHit || properties.rateLimit.enabled.not()
    }
    
    override fun afterCompletion(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any,
        ex: Exception?
    ) {
        val startTime = request.getAttribute("startTime") as? Long ?: return
        val rateLimitHit = request.getAttribute("rateLimitHit") as? Boolean ?: false
        
        val latency = System.currentTimeMillis() - startTime
        
        val requestWrapper = request as? ContentCachingRequestWrapper ?: request
        val responseWrapper = response as? ContentCachingResponseWrapper ?: response
        
        val requestSize = requestWrapper.contentAsByteArray.size.toLong()
        val responseSize = if (responseWrapper is ContentCachingResponseWrapper) {
            responseWrapper.contentAsByteArray.size.toLong()
        } else {
            0L
        }
        
        val logEvent = ApiLogEvent(
            endpoint = request.requestURI ?: "",
            method = request.method ?: "UNKNOWN",
            requestSize = requestSize,
            responseSize = responseSize,
            status = response.status,
            latency = latency,
            timestamp = Instant.now(),
            serviceName = properties.serviceName,
            rateLimitHit = rateLimitHit
        )
        
        // Send log asynchronously
        logSender.sendLog(logEvent)
    }
}

