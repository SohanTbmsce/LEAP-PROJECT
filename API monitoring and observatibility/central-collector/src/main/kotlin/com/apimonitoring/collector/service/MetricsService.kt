package com.apimonitoring.collector.service

import com.apimonitoring.collector.model.ApiLog
import com.apimonitoring.collector.repository.LogsRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.aggregation.Aggregation
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class MetricsService(
    @org.springframework.beans.factory.annotation.Qualifier("logsMongoTemplate")
    private val mongoTemplate: MongoTemplate,
    private val logsRepository: LogsRepository
) {
    
    data class MetricsSummary(
        val slowApiCount: Long,
        val brokenApiCount: Long,
        val averageLatency: Double,
        val rateLimitViolations: Long,
        val totalRequests: Long,
        val timeRange: TimeRange
    ) {
        data class TimeRange(
            val start: Instant,
            val end: Instant
        )
    }
    
    fun getMetricsSummary(
        serviceName: String? = null,
        startTime: Instant? = null,
        endTime: Instant? = null
    ): MetricsSummary {
        val end = endTime ?: Instant.now()
        val start = startTime ?: end.minus(1, ChronoUnit.HOURS)
        
        val criteriaBuilder = Criteria.where("timestamp").gte(start).lte(end)
        serviceName?.let { criteriaBuilder.and("serviceName").`is`(it) }
        val criteria = criteriaBuilder
        
        val matchOperation = Aggregation.match(criteria)
        
        // Count slow APIs (>500ms)
        val slowApiCount = mongoTemplate.aggregate(
            Aggregation.newAggregation(
                matchOperation,
                Aggregation.match(Criteria.where("latency").gt(500)),
                Aggregation.count().`as`("count")
            ),
            ApiLog::class.java,
            java.util.Map::class.java
        ).mappedResults.firstOrNull()?.get("count") as? Number ?: 0L
        
        // Count broken APIs (5xx)
        val brokenApiCount = mongoTemplate.aggregate(
            Aggregation.newAggregation(
                matchOperation,
                Aggregation.match(Criteria.where("status").gte(500).lt(600)),
                Aggregation.count().`as`("count")
            ),
            ApiLog::class.java,
            java.util.Map::class.java
        ).mappedResults.firstOrNull()?.get("count") as? Number ?: 0L
        
        // Average latency
        val avgLatencyResult = mongoTemplate.aggregate(
            Aggregation.newAggregation(
                matchOperation,
                Aggregation.group().avg("latency").`as`("avgLatency")
            ),
            ApiLog::class.java,
            java.util.Map::class.java
        ).mappedResults.firstOrNull()?.get("avgLatency") as? Number ?: 0.0
        
        // Rate limit violations
        val rateLimitViolations = mongoTemplate.aggregate(
            Aggregation.newAggregation(
                matchOperation,
                Aggregation.match(Criteria.where("rateLimitHit").`is`(true)),
                Aggregation.count().`as`("count")
            ),
            ApiLog::class.java,
            java.util.Map::class.java
        ).mappedResults.firstOrNull()?.get("count") as? Number ?: 0L
        
        // Total requests
        val totalRequests = mongoTemplate.aggregate(
            Aggregation.newAggregation(
                matchOperation,
                Aggregation.count().`as`("count")
            ),
            ApiLog::class.java,
            java.util.Map::class.java
        ).mappedResults.firstOrNull()?.get("count") as? Number ?: 0L
        
        return MetricsSummary(
            slowApiCount = slowApiCount.toLong(),
            brokenApiCount = brokenApiCount.toLong(),
            averageLatency = avgLatencyResult.toDouble(),
            rateLimitViolations = rateLimitViolations.toLong(),
            totalRequests = totalRequests.toLong(),
            timeRange = MetricsSummary.TimeRange(start, end)
        )
    }
}

