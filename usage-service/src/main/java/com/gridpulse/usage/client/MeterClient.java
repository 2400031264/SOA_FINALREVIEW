package com.gridpulse.usage.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Resolved through Eureka and load-balanced across all meter-service instances. */
@FeignClient(name = "meter-service")
public interface MeterClient {
    @GetMapping("/api/meters/{id}")
    MeterDto getMeter(@PathVariable("id") Long id);
}
