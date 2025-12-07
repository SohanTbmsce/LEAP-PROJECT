package com.apimonitoring.example.controller

import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api")
class ExampleController {
    
    @GetMapping("/hello")
    fun hello(): Map<String, String> {
        return mapOf("message" to "Hello from example service!")
    }
    
    @GetMapping("/slow")
    fun slowEndpoint(): Map<String, String> {
        Thread.sleep(600) // Simulate slow request
        return mapOf("message" to "This is a slow endpoint")
    }
    
    @GetMapping("/error")
    fun errorEndpoint(): Map<String, String> {
        throw RuntimeException("Simulated error")
    }
    
    @PostMapping("/data")
    fun createData(@RequestBody data: Map<String, Any>): Map<String, Any> {
        return mapOf("id" to "123", "data" to data)
    }
}

