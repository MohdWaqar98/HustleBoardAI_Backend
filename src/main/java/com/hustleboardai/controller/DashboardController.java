package com.hustleboardai.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
@CrossOrigin(origins = "*")
public class DashboardController {

    @GetMapping("/home")
    public ResponseEntity<Map<String, String>> getDashboardHome(Authentication authentication) {
        Map<String, String> response = new HashMap<>();
        response.put("message", "Welcome to Dashboard!");
        response.put("user", authentication.getName());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/profile")
    public ResponseEntity<Map<String, String>> getUserProfile(Authentication authentication) {
        Map<String, String> response = new HashMap<>();
        response.put("message", "User Profile");
        response.put("email", authentication.getName());
        return ResponseEntity.ok(response);
    }
}
