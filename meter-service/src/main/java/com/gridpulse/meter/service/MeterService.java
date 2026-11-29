package com.gridpulse.meter.service;

import com.gridpulse.meter.dto.MeterRequest;
import com.gridpulse.meter.model.Meter;
import com.gridpulse.meter.model.MeterStatus;
import com.gridpulse.meter.repository.MeterRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class MeterService {
    private final MeterRepository repo;

    public MeterService(MeterRepository repo) {
        this.repo = repo;
    }

    public Meter create(MeterRequest req) {
        return repo.save(new Meter(req.userId(), req.location(),
                req.status() == null ? MeterStatus.ACTIVE : req.status()));
    }

    @Transactional(readOnly = true)
    public Meter getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Meter " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<Meter> getAll(MeterStatus status) {
        return status == null ? repo.findAll() : repo.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<Meter> getByUser(Long userId) {
        return repo.findByUserId(userId);
    }

    public Meter update(Long id, MeterRequest req) {
        Meter m = getById(id);
        m.setUserId(req.userId());
        m.setLocation(req.location());
        if (req.status() != null) m.setStatus(req.status());
        return repo.save(m);
    }

    public Meter updateStatus(Long id, MeterStatus status) {
        Meter m = getById(id);
        m.setStatus(status);
        return repo.save(m);
    }

    public void delete(Long id) {
        repo.delete(getById(id));
    }
}
