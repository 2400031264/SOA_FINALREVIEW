package com.gridpulse.meter.repository;

import com.gridpulse.meter.model.Meter;
import com.gridpulse.meter.model.MeterStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MeterRepository extends JpaRepository<Meter, Long> {
    List<Meter> findByUserId(Long userId);
    List<Meter> findByStatus(MeterStatus status);
}
