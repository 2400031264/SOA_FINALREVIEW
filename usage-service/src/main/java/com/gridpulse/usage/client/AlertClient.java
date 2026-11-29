package com.gridpulse.usage.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "alert-service")
public interface AlertClient {
    @PostMapping("/api/alerts/evaluate")
    AlertEvaluationResponse evaluate(@RequestBody AlertEvaluationRequest request);
}
