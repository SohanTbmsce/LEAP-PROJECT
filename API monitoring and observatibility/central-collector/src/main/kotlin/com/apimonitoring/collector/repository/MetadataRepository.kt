package com.apimonitoring.collector.repository

import com.apimonitoring.collector.model.Incident
import com.apimonitoring.collector.model.ServiceMetadata
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class MetadataRepository(
    @org.springframework.beans.factory.annotation.Qualifier("metadataMongoTemplate")
    private val mongoTemplate: MongoTemplate
) {
    
    fun saveIncident(incident: Incident): Incident {
        return mongoTemplate.save(incident)
    }
    
    fun findIncidentById(id: String): Incident? {
        return mongoTemplate.findById(id, Incident::class.java)
    }
    
    fun findIncidents(
        serviceName: String? = null,
        status: Incident.IncidentStatus? = null,
        pageable: Pageable
    ): Page<Incident> {
        val query = Query()
        
        serviceName?.let { query.addCriteria(Criteria.where("serviceName").`is`(it)) }
        status?.let { query.addCriteria(Criteria.where("status").`is`(it)) }
        
        query.with(pageable)
        query.with(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"))
        
        val total = mongoTemplate.count(query, Incident::class.java)
        val incidents = mongoTemplate.find(query, Incident::class.java)
        
        return org.springframework.data.domain.PageImpl(incidents, pageable, total)
    }
    
    fun updateIncidentWithOptimisticLock(
        id: String,
        expectedVersion: Long,
        updateFn: (Incident) -> Incident
    ): Incident? {
        val existing = findIncidentById(id) ?: return null
        
        if (existing.version != expectedVersion) {
            throw OptimisticLockingException("Version mismatch: expected $expectedVersion, got ${existing.version}")
        }
        
        val updated = updateFn(existing).copy(
            version = existing.version + 1,
            updatedAt = Instant.now()
        )
        
        return mongoTemplate.save(updated)
    }
    
    fun saveServiceMetadata(metadata: ServiceMetadata): ServiceMetadata {
        return mongoTemplate.save(metadata)
    }
    
    fun findServiceMetadata(serviceName: String): ServiceMetadata? {
        val query = Query(Criteria.where("serviceName").`is`(serviceName))
        return mongoTemplate.findOne(query, ServiceMetadata::class.java)
    }
    
    class OptimisticLockingException(message: String) : RuntimeException(message)
}

