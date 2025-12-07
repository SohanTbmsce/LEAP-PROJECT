package com.apimonitoring.client.tracking

import com.apimonitoring.client.config.TrackingClientProperties
import com.apimonitoring.client.model.ApiLogEvent
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.scheduling.annotation.Async
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import reactor.core.publisher.Mono
import java.time.Duration

class LogSender(
    private val properties: TrackingClientProperties,
    private val objectMapper: ObjectMapper,
    private val webClient: WebClient
) {
    private val logger = LoggerFactory.getLogger(LogSender::class.java)
    
    @Async
    fun sendLog(logEvent: ApiLogEvent) {
        try {
            val json = objectMapper.writeValueAsString(logEvent)
            
            webClient.post()
                .uri("${properties.collectorUrl}/api/logs")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue(json)
                .retrieve()
                .bodyToMono(String::class.java)
                .timeout(Duration.ofSeconds(5))
                .onErrorResume { ex ->
                    logger.warn("Failed to send log to collector: ${ex.message}", ex)
                    Mono.empty()
                }
                .subscribe()
        } catch (e: Exception) {
            logger.warn("Error sending log event: ${e.message}", e)
        }
    }
}

