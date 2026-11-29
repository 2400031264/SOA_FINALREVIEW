package com.gridpulse.alert.service;

import com.gridpulse.alert.client.MeterClient;
import com.gridpulse.alert.client.MeterDto;
import com.gridpulse.alert.dto.*;
import com.gridpulse.alert.model.Alert;
import com.gridpulse.alert.model.AlertStatus;
import com.gridpulse.alert.repository.AlertRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class AlertService {
    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final AlertRepository repo;
    private final MeterClient meterClient;
    private final double defaultThreshold;

    public AlertService(AlertRepository repo, MeterClient meterClient,
                        @Value("${alert.default-threshold:500.0}") double defaultThreshold) {
        this.repo = repo;
        this.meterClient = meterClient;
        this.defaultThreshold = defaultThreshold;
    }

    public Alert create(AlertRequest req) {
        fetchMeter(req.meterId());
        return repo.save(new Alert(req.meterId(), req.thresholdValue(), AlertStatus.ACTIVE));
    }

    @Transactional(readOnly = true)
    public Alert getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alert " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<Alert> getAll(AlertStatus status) {
        return status == null ? repo.findAll() : repo.findByAlertStatus(status);
    }

    @Transactional(readOnly = true)
    public List<Alert> getByMeter(Long meterId) {
        return repo.findByMeterId(meterId);
    }

    public Alert updateThreshold(Long id, Double threshold) {
        Alert a = getById(id);
        a.setThresholdValue(threshold);
        a.setAlertStatus(AlertStatus.ACTIVE);
        a.setTriggeredValue(null);
        a.setTriggeredAt(null);
        return repo.save(a);
    }

    public Alert updateStatus(Long id, AlertStatus status) {
        Alert a = getById(id);
        a.setAlertStatus(status);
        return repo.save(a);
    }

    public void delete(Long id) {
        repo.delete(getById(id));
    }

    /** Called by usage-service for every new reading (Usage -> Alert -> Meter). */
    public EvaluationResponse evaluate(EvaluationRequest req) {
        fetchMeter(req.meterId());
        LocalDateTime when = req.timestamp() == null ? LocalDateTime.now() : req.timestamp();
        List<Alert> triggered = new ArrayList<>();

        for (Alert a : repo.findByMeterIdAndAlertStatusAndThresholdValueLessThan(
                req.meterId(), AlertStatus.ACTIVE, req.consumptionUnits())) {
            triggered.add(trigger(a, req.consumptionUnits(), when));
        }

        // Meters with no configured rule fall back to the platform-wide default threshold.
        if (triggered.isEmpty() && !repo.existsByMeterId(req.meterId()) && req.consumptionUnits() > defaultThreshold) {
            triggered.add(trigger(new Alert(req.meterId(), defaultThreshold, AlertStatus.ACTIVE),
                    req.consumptionUnits(), when));
        }
        return new EvaluationResponse(!triggered.isEmpty(), triggered.size(),
                triggered.stream().map(Alert::getAlertId).toList());
    }

    private Alert trigger(Alert a, Double units, LocalDateTime when) {
        a.setAlertStatus(AlertStatus.TRIGGERED);
        a.setTriggeredValue(units);
        a.setTriggeredAt(when);
        Alert saved = repo.save(a);
        // Notification hook: replace with e-mail / SMS / push integration.
        log.warn("THRESHOLD BREACH meter={} consumption={} threshold={}", a.getMeterId(), units, a.getThresholdValue());
        return saved;
    }

    public MeterDto fetchMeter(Long meterId) {
        try {
            MeterDto m = meterClient.getMeter(meterId);
            if (m == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Meter service returned no data");
            return m;
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Meter " + meterId + " not found");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Meter service unavailable");
        }
    }

    /** USER callers may only see alerts of their own meters. */
    @Transactional(readOnly = true)
    public void assertAccess(Long meterId, String role, Long callerId) {
        if ("USER".equals(role)) {
            MeterDto m = fetchMeter(meterId);
            if (m.userId() == null || !m.userId().equals(callerId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this meter");
            }
        }
    }
}
