package com.apimonitoring.collector.repository

import com.apimonitoring.collector.model.Alert
import com.apimonitoring.collector.model.ApiLog
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class LogsRepository(
    @org.springframework.beans.factory.annotation.Qualifier("logsMongoTemplate")
    private val mongoTemplate: MongoTemplate
) {
    
    fun save(log: ApiLog): ApiLog {
        return mongoTemplate.save(log)
    }
    
    fun findLogs(
        serviceName: String? = null,
        endpoint: String? = null,
        status: Int? = null,
        slowOnly: Boolean = false,
        error5xxOnly: Boolean = false,
        rateLimitHitOnly: Boolean = false,
        startTime: Instant? = null,
        endTime: Instant? = null,
        pageable: Pageable
    ): Page<ApiLog> {
        val query = Query()
        
        serviceName?.let { query.addCriteria(Criteria.where("serviceName").`is`(it)) }
        endpoint?.let { query.addCriteria(Criteria.where("endpoint").regex(it, "i")) }
        status?.let { query.addCriteria(Criteria.where("status").`is`(it)) }
        
        if (slowOnly) {
            query.addCriteria(Criteria.where("latency").gt(500))
        }
        
        if (error5xxOnly) {
            query.addCriteria(Criteria.where("status").gte(500).lt(600))
        }
        
        if (rateLimitHitOnly) {
            query.addCriteria(Criteria.where("rateLimitHit").`is`(true))
        }
        
        startTime?.let { query.addCriteria(Criteria.where("timestamp").gte(it)) }
        endTime?.let { query.addCriteria(Criteria.where("timestamp").lte(it)) }
        
        query.with(pageable)
        query.with(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "timestamp"))
        
        val total = mongoTemplate.count(query, ApiLog::class.java)
        val logs = mongoTemplate.find(query, ApiLog::class.java)
        
        return org.springframework.data.domain.PageImpl(logs, pageable, total)
    }
    
    fun saveAlert(alert: Alert): Alert {
        return mongoTemplate.save(alert)
    }
    
    fun findAlertById(id: String): Alert? {
        return mongoTemplate.findById(id, Alert::class.java)
    }
    
    fun findAlerts(
        serviceName: String? = null,
        type: Alert.AlertType? = null,
        resolved: Boolean? = null,
        pageable: Pageable
    ): Page<Alert> {
        val query = Query()
        
        serviceName?.let { query.addCriteria(Criteria.where("serviceName").`is`(it)) }
        type?.let { query.addCriteria(Criteria.where("type").`is`(it)) }
        resolved?.let { query.addCriteria(Criteria.where("resolved").`is`(it)) }
        
        query.with(pageable)
        query.with(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "timestamp"))
        
        val total = mongoTemplate.count(query, Alert::class.java)
        val alerts = mongoTemplate.find(query, Alert::class.java)
        
        return org.springframework.data.domain.PageImpl(alerts, pageable, total)
    }
}

