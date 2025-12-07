package com.apimonitoring.collector.config

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import org.springframework.data.mongodb.MongoDatabaseFactory
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory

@Configuration
class DualMongoConfig {
    
    @Primary
    @Bean(name = "logsMongoTemplate")
    fun logsMongoTemplate(
        @Qualifier("logsMongoFactory") logsMongoFactory: MongoDatabaseFactory
    ): MongoTemplate {
        return MongoTemplate(logsMongoFactory)
    }
    
    @Bean(name = "metadataMongoTemplate")
    fun metadataMongoTemplate(
        @Qualifier("metadataMongoFactory") metadataMongoFactory: MongoDatabaseFactory
    ): MongoTemplate {
        return MongoTemplate(metadataMongoFactory)
    }
    
    @Primary
    @Bean(name = "logsMongoFactory")
    fun logsMongoFactory(): MongoDatabaseFactory {
        val connectionString = System.getenv("LOGS_MONGODB_URI") 
            ?: "mongodb://localhost:27017/api_logs"
        return SimpleMongoClientDatabaseFactory(connectionString)
    }
    
    @Bean(name = "metadataMongoFactory")
    fun metadataMongoFactory(): MongoDatabaseFactory {
        val connectionString = System.getenv("METADATA_MONGODB_URI") 
            ?: "mongodb://localhost:27018/api_metadata"
        return SimpleMongoClientDatabaseFactory(connectionString)
    }
}

