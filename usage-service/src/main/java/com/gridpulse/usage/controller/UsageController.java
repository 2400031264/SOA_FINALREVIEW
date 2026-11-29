package com.gridpulse.usage.controller;

import com.gridpulse.usage.dto.*;
import com.gridpulse.usage.model.UsageRecord;
import com.gridpulse.usage.service.UsageService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/usage")
public class UsageController {
    private final UsageService service;

    public UsageController(UsageService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsageResponse record(@Valid @RequestBody UsageRequest req) {
        return service.record(req);
    }

    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.CREATED)
    public List<UsageResponse> recordBatch(@RequestBody List<UsageRequest> requests) {
        return service.recordBatch(requests);
    }

    @GetMapping("/meter/{meterId}")
    public List<UsageRecord> history(
            @PathVariable Long meterId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        service.assertAccess(meterId, role, userId);
        return service.history(meterId, from, to, page, size);
    }

    @GetMapping("/meter/{meterId}/report")
    public UsageReport report(
            @PathVariable Long meterId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        service.assertAccess(meterId, role, userId);
        return service.report(meterId, from, to);
    }
}
