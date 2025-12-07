package com.apimonitoring.collector.controller

import com.apimonitoring.collector.service.MetricsService
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.Instant

@RestController
@RequestMapping("/api/metrics")
class MetricsController(
    private val metricsService: MetricsService
) {
    
    @GetMapping("/summary")
    fun getMetricsSummary(
        @RequestParam(required = false) serviceName: String?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) startTime: Instant?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) endTime: Instant?
    ): ResponseEntity<MetricsService.MetricsSummary> {
        val summary = metricsService.getMetricsSummary(serviceName, startTime, endTime)
        return ResponseEntity.ok(summary)
    }
}

