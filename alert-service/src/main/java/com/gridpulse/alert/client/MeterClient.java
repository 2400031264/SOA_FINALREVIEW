package com.gridpulse.alert.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "meter-service")
public interface MeterClient {
    @GetMapping("/api/meters/{id}")
    MeterDto getMeter(@PathVariable("id") Long id);
}
