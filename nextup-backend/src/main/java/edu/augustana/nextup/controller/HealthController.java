package edu.augustana.nextup.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Public liveness check for deployment platforms (for example Render health
 * checks). It deliberately returns no configuration, user, or database detail.
 */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "nextup-backend");
    }
}
