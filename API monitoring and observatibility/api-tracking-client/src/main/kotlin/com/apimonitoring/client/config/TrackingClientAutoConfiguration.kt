package com.apimonitoring.client.config

import com.apimonitoring.client.ratelimit.TokenBucketRateLimiter
import com.apimonitoring.client.tracking.ApiTrackingInterceptor
import com.apimonitoring.client.tracking.LogSender
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.web.client.RestTemplate
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.web.filter.OncePerRequestFilter
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.util.ContentCachingRequestWrapper
import org.springframework.web.util.ContentCachingResponseWrapper

@Configuration
@EnableConfigurationProperties(TrackingClientProperties::class)
@ConditionalOnProperty(prefix = "api.tracking", name = ["enabled"], havingValue = "true", matchIfMissing = true)
@EnableAsync
class TrackingClientAutoConfiguration(
    private val properties: TrackingClientProperties
) : WebMvcConfigurer {
    
    @Bean
    fun objectMapper(): ObjectMapper {
        return jacksonObjectMapper().apply {
            registerModule(JavaTimeModule())
        }
    }
    
    @Bean
    fun webClient(): WebClient {
        return WebClient.builder()
            .build()
    }
    
    @Bean
    fun rateLimiter(): TokenBucketRateLimiter {
        return TokenBucketRateLimiter(properties)
    }
    
    @Bean
    fun logSender(
        objectMapper: ObjectMapper,
        webClient: WebClient
    ): LogSender {
        return LogSender(properties, objectMapper, webClient)
    }
    
    @Bean
    fun apiTrackingInterceptor(
        rateLimiter: TokenBucketRateLimiter,
        logSender: LogSender
    ): ApiTrackingInterceptor {
        return ApiTrackingInterceptor(properties, rateLimiter, logSender)
    }
    
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(apiTrackingInterceptor(rateLimiter(), logSender(objectMapper(), webClient())))
            .addPathPatterns("/**")
            .excludePathPatterns("/actuator/**", "/error")
    }
    
    @Bean
    fun contentCachingFilter(): FilterRegistrationBean<OncePerRequestFilter> {
        val filter = object : OncePerRequestFilter() {
            override fun doFilterInternal(
                request: HttpServletRequest,
                response: HttpServletResponse,
                filterChain: FilterChain
            ) {
                val wrappedRequest = ContentCachingRequestWrapper(request)
                val wrappedResponse = ContentCachingResponseWrapper(response)
                filterChain.doFilter(wrappedRequest, wrappedResponse)
                wrappedResponse.copyBodyToResponse()
            }
        }
        val registration = FilterRegistrationBean<OncePerRequestFilter>()
        registration.filter = filter
        registration.addUrlPatterns("/*")
        registration.order = 1
        return registration
    }
}

