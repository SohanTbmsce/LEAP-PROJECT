package com.apimonitoring.collector.controller

import com.apimonitoring.collector.security.JwtTokenProvider
import org.springframework.http.ResponseEntity
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.*
import java.util.*

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val jwtTokenProvider: JwtTokenProvider,
    private val passwordEncoder: PasswordEncoder
) {
    
    // Simple in-memory user store for demo purposes
    private val users = mapOf(
        "admin" to passwordEncoder.encode("admin123"),
        "user" to passwordEncoder.encode("user123")
    )
    
    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<LoginResponse> {
        val encodedPassword = users[request.username]
        
        if (encodedPassword != null && passwordEncoder.matches(request.password, encodedPassword)) {
            val token = jwtTokenProvider.generateToken(request.username)
            return ResponseEntity.ok(LoginResponse(token))
        }
        
        return ResponseEntity.status(401).build()
    }
    
    data class LoginRequest(
        val username: String,
        val password: String
    )
    
    data class LoginResponse(
        val token: String
    )
}

