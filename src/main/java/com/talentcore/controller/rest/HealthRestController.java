package com.talentcore.controller.rest;

import com.talentcore.dto.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HealthRestController {

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getHealth() {
        Map<String, Object> healthData = new HashMap<>();
        healthData.put("status", "UP");
        healthData.put("service", "TalentCore Enterprise HRMS");
        healthData.put("timestamp", LocalDateTime.now());
        healthData.put("uptimeMs", ManagementFactory.getRuntimeMXBean().getUptime());
        healthData.put("javaVersion", System.getProperty("java.version"));

        return ResponseEntity.ok(ApiResponse.success("Service is healthy and running", healthData));
    }
}
