package com.example.webauthn.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/protected")
public class ProtectedController {

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile(Authentication authentication) {
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("username", authentication.getName());
        profile.put("message", "This is a protected resource accessed with a valid JWT.");
        profile.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(profile);
    }
}
