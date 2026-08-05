package com.payflow.common.web;

import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Minimal liveness endpoint used to verify the Phase 0 skeleton and wiring
 * (correlation id, JSON serialization, OpenAPI). Business endpoints arrive in
 * later phases under the same {@code /api/v1} prefix.
 */
@RestController
@RequestMapping("${app.api.base-path}")
public class PingController {

    @Value("${spring.application.name}")
    private String appName;

    @GetMapping("/ping")
    public Map<String, Object> ping() {
        return Map.of(
                "app", appName,
                "status", "UP",
                "timestamp", Instant.now().toString());
    }
}
