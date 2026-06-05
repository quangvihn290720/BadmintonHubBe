package com.badmintonhub.adapter.in.web.health;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HealthController {

    @GetMapping("/api/v1/health")
    ApiResponse<HealthResponse> health() {
        return ApiResponse.success(new HealthResponse("UP"));
    }

    record HealthResponse(String status) {
    }
}