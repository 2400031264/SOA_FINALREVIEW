package com.gridpulse.meter.controller;

import com.gridpulse.meter.dto.MeterRequest;
import com.gridpulse.meter.model.Meter;
import com.gridpulse.meter.model.MeterStatus;
import com.gridpulse.meter.service.MeterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Identity headers (X-User-Id / X-User-Role) are injected by the API Gateway after JWT validation.
 * Calls from other services (no headers) are treated as trusted internal calls.
 */
@RestController
@RequestMapping("/api/meters")
public class MeterController {
    private final MeterService service;

    public MeterController(MeterService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Meter create(@Valid @RequestBody MeterRequest req) {
        return service.create(req);
    }

    @GetMapping
    public List<Meter> list(@RequestParam(required = false) MeterStatus status,
                            @RequestHeader(value = "X-User-Role", required = false) String role,
                            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        if ("USER".equals(role)) return service.getByUser(userId);
        return service.getAll(status);
    }

    @GetMapping("/my")
    public List<Meter> mine(@RequestHeader("X-User-Id") Long userId) {
        return service.getByUser(userId);
    }

    @GetMapping("/user/{userId}")
    public List<Meter> byUser(@PathVariable Long userId,
                              @RequestHeader(value = "X-User-Role", required = false) String role,
                              @RequestHeader(value = "X-User-Id", required = false) Long callerId) {
        if ("USER".equals(role) && !userId.equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own meters");
        }
        return service.getByUser(userId);
    }

    @GetMapping("/{id}")
    public Meter get(@PathVariable Long id,
                     @RequestHeader(value = "X-User-Role", required = false) String role,
                     @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        Meter m = service.getById(id);
        if ("USER".equals(role) && !m.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this meter");
        }
        return m;
    }

    @PutMapping("/{id}")
    public Meter update(@PathVariable Long id, @Valid @RequestBody MeterRequest req) {
        return service.update(id, req);
    }

    @PatchMapping("/{id}/status")
    public Meter updateStatus(@PathVariable Long id, @RequestParam MeterStatus value) {
        return service.updateStatus(id, value);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
