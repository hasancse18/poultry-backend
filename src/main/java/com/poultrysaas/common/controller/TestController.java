package com.poultrysaas.common.controller;

import com.poultrysaas.common.response.ApiResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class TestController {

    private final Clock clock;

    public TestController(Clock clock) {
        this.clock = clock;
    }

    @GetMapping("/test")
    public ApiResponse<Map<String, Object>> test() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", "poultrysaas");
        data.put("status", "UP");
        data.put("apiVersion", "v1");
        data.put("timestamp", Instant.now(clock).toString());
        return ApiResponse.ok("Service is up", data);
    }
}
