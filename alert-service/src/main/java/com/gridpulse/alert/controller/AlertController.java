package com.gridpulse.alert.controller;

import com.gridpulse.alert.dto.*;
import com.gridpulse.alert.model.Alert;
import com.gridpulse.alert.model.AlertStatus;
import com.gridpulse.alert.service.AlertService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {
    private final AlertService service;

    public AlertController(AlertService service) {
        this.service = service;
    }

    /** ADMIN (enforced at gateway): configure a threshold rule for a meter. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Alert create(@Valid @RequestBody AlertRequest req) {
        return service.create(req);
    }

    /** Internal endpoint used by usage-service. */
    @PostMapping("/evaluate")
    public EvaluationResponse evaluate(@Valid @RequestBody EvaluationRequest req) {
        return service.evaluate(req);
    }

    @GetMapping
    public List<Alert> list(@RequestParam(required = false) AlertStatus status,
                            @RequestHeader(value = "X-User-Role", required = false) String role) {
        if ("USER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Use /api/alerts/meter/{meterId} for your own meters");
        }
        return service.getAll(status);
    }

    @GetMapping("/meter/{meterId}")
    public List<Alert> byMeter(@PathVariable Long meterId,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        service.assertAccess(meterId, role, userId);
        return service.getByMeter(meterId);
    }

    @GetMapping("/{id}")
    public Alert get(@PathVariable Long id,
                     @RequestHeader(value = "X-User-Role", required = false) String role,
                     @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        Alert a = service.getById(id);
        service.assertAccess(a.getMeterId(), role, userId);
        return a;
    }

    @PutMapping("/{id}")
    public Alert updateThreshold(@PathVariable Long id, @Valid @RequestBody ThresholdUpdate req) {
        return service.updateThreshold(id, req.thresholdValue());
    }

    @PatchMapping("/{id}/status")
    public Alert updateStatus(@PathVariable Long id, @RequestParam AlertStatus value) {
        return service.updateStatus(id, value);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
