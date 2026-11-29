package com.gridpulse.alert.repository;

import com.gridpulse.alert.model.Alert;
import com.gridpulse.alert.model.AlertStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findByMeterId(Long meterId);
    List<Alert> findByAlertStatus(AlertStatus status);
    boolean existsByMeterId(Long meterId);
    /** Armed rules whose threshold is below the measured consumption, i.e. breached rules. */
    List<Alert> findByMeterIdAndAlertStatusAndThresholdValueLessThan(Long meterId, AlertStatus status, Double value);
}
