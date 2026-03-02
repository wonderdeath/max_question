package com.example.webauthn.controller;

import com.example.webauthn.dto.*;
import com.example.webauthn.service.WebAuthnService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final WebAuthnService webAuthnService;

    public AuthController(WebAuthnService webAuthnService) {
        this.webAuthnService = webAuthnService;
    }

    @PostMapping("/register/start")
    public ResponseEntity<Map<String, Object>> startRegistration(@RequestBody RegistrationStartRequest request) {
        try {
            Map<String, Object> options = webAuthnService.startRegistration(request.getUsername());
            return ResponseEntity.ok(options);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/register/finish")
    public ResponseEntity<Map<String, Object>> finishRegistration(@RequestBody RegistrationFinishRequest request) {
        try {
            Map<String, Object> result = webAuthnService.finishRegistration(
                    request.getSessionId(), request.getCredential());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login/start")
    public ResponseEntity<Map<String, Object>> startAuthentication(@RequestBody AuthenticationStartRequest request) {
        try {
            Map<String, Object> options = webAuthnService.startAuthentication(request.getUsername());
            return ResponseEntity.ok(options);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login/finish")
    public ResponseEntity<Map<String, Object>> finishAuthentication(@RequestBody AuthenticationFinishRequest request) {
        try {
            Map<String, Object> result = webAuthnService.finishAuthentication(
                    request.getSessionId(), request.getCredential());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
