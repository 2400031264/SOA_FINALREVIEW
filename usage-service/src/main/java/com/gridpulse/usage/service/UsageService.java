package com.gridpulse.usage.service;

import com.gridpulse.usage.client.*;
import com.gridpulse.usage.dto.*;
import com.gridpulse.usage.model.UsageRecord;
import com.gridpulse.usage.repository.UsageRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Inter-service flow:  Usage -> Meter (validate meter is ACTIVE) -> save reading -> Usage -> Alert
 * (threshold evaluation), and Alert -> Meter (validates the meter again on its side).
 */
@Service
public class UsageService {
    private static final Logger log = LoggerFactory.getLogger(UsageService.class);
    private static final LocalDateTime EPOCH = LocalDateTime.of(1970, 1, 1, 0, 0);
    static final int MAX_BATCH = 1000;

    private final UsageRepository repo;
    private final MeterClient meterClient;
    private final AlertClient alertClient;

    public UsageService(UsageRepository repo, MeterClient meterClient, AlertClient alertClient) {
        this.repo = repo;
        this.meterClient = meterClient;
        this.alertClient = alertClient;
    }

    @Transactional
    public UsageResponse record(UsageRequest req) {
        checkRequest(req);
        fetchMeter(req.meterId(), true);
        UsageRecord saved = repo.save(toEntity(req));
        boolean breached = evaluate(saved.getMeterId(), saved.getConsumptionUnits(), saved.getTimestamp());
        return UsageResponse.from(saved, breached);
    }

    /** High-frequency ingestion: one meter validation + one alert evaluation per meter per batch. */
    @Transactional
    public List<UsageResponse> recordBatch(List<UsageRequest> requests) {
        if (requests == null || requests.isEmpty() || requests.size() > MAX_BATCH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Batch must contain 1 to " + MAX_BATCH + " readings");
        }
        requests.forEach(this::checkRequest);
        requests.stream().map(UsageRequest::meterId).collect(Collectors.toSet())
                .forEach(id -> fetchMeter(id, true));

        List<UsageRecord> saved = repo.saveAll(requests.stream().map(this::toEntity).toList());
        Map<Long, UsageRecord> peak = saved.stream().collect(Collectors.toMap(
                UsageRecord::getMeterId, Function.identity(),
                (a, b) -> a.getConsumptionUnits() >= b.getConsumptionUnits() ? a : b));
        Map<Long, Boolean> breached = new HashMap<>();
        peak.forEach((id, u) -> breached.put(id, evaluate(id, u.getConsumptionUnits(), u.getTimestamp())));

        return saved.stream()
                .map(u -> UsageResponse.from(u, u == peak.get(u.getMeterId()) && breached.getOrDefault(u.getMeterId(), false)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UsageRecord> history(Long meterId, LocalDateTime from, LocalDateTime to, int page, int size) {
        return repo.findByMeterIdAndTimestampBetweenOrderByTimestampDesc(meterId,
                from == null ? EPOCH : from, to == null ? LocalDateTime.now().plusDays(1) : to,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 1000)));
    }

    @Transactional(readOnly = true)
    public UsageReport report(Long meterId, LocalDateTime from, LocalDateTime to) {
        UsageStats s = repo.stats(meterId, from == null ? EPOCH : from,
                to == null ? LocalDateTime.now().plusDays(1) : to);
        return new UsageReport(meterId, s.total(), s.average(), s.peak(), s.count(), from, to);
    }

    /** USER callers may only read usage of their own meters (ownership resolved via Meter service). */
    public void assertAccess(Long meterId, String role, Long callerId) {
        if ("USER".equals(role)) {
            MeterDto meter = fetchMeter(meterId, false);
            if (meter.userId() == null || !meter.userId().equals(callerId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this meter");
            }
        }
    }

    private MeterDto fetchMeter(Long meterId, boolean requireActive) {
        MeterDto meter;
        try {
            meter = meterClient.getMeter(meterId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Meter " + meterId + " not found");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Meter service unavailable");
        }
        if (meter == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Meter service returned no data");
        }
        if (requireActive && !"ACTIVE".equals(meter.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Meter " + meterId + " is " + meter.status());
        }
        return meter;
    }

    /** Telemetry must never be lost because alerting is down, so failures are logged, not propagated. */
    private boolean evaluate(Long meterId, Double units, LocalDateTime ts) {
        try {
            AlertEvaluationResponse r = alertClient.evaluate(new AlertEvaluationRequest(meterId, units, ts));
            return r != null && r.breached();
        } catch (Exception e) {
            log.warn("Alert evaluation failed for meter {}: {}", meterId, e.getMessage());
            return false;
        }
    }

    private void checkRequest(UsageRequest r) {
        if (r == null || r.meterId() == null || r.consumptionUnits() == null || r.consumptionUnits() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "meterId and non-negative consumptionUnits are required");
        }
    }

    private UsageRecord toEntity(UsageRequest r) {
        return new UsageRecord(r.meterId(), r.consumptionUnits(),
                r.timestamp() == null ? LocalDateTime.now() : r.timestamp());
    }
}
