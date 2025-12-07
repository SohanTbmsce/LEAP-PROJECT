package com.apimonitoring.collector

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class CentralCollectorApplication

fun main(args: Array<String>) {
    runApplication<CentralCollectorApplication>(*args)
}

