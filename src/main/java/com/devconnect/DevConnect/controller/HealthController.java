package com.devconnect.DevConnect.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@Tag(name = "System API", description = "Health and application status endpoints.")
public class HealthController {

    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Returns a plain-text health confirmation.")
    public String getHealth() {
        return "DevConnect Application is LIVE and HEALTHY!!!";
    }

    @GetMapping("/api/v1/status")
    @Operation(summary = "Application status", description = "Returns the current application status, version, and server time.")
    public Map<String, Object> getStatus() {
        Map<String, Object> map = new HashMap<>();
        map.put("Status", "Live and Healthy");
        map.put("Application : ","DevConnect");
        map.put("Version : ","1.0.0");
        map.put("DateTime", LocalDateTime.now());

        return map;
    }
}
