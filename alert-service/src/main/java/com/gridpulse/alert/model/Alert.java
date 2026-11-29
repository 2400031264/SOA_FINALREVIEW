package com.gridpulse.alert.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
public class Alert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "alert_id")
    private Long alertId;

    @Column(name = "meter_id", nullable = false)
    private Long meterId;

    @Column(name = "threshold_value", nullable = false)
    private Double thresholdValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_status", nullable = false, length = 20)
    private AlertStatus alertStatus = AlertStatus.ACTIVE;

    @Column(name = "triggered_value")
    private Double triggeredValue;

    @Column(name = "triggered_at")
    private LocalDateTime triggeredAt;

    public Alert() { }

    public Alert(Long meterId, Double thresholdValue, AlertStatus alertStatus) {
        this.meterId = meterId;
        this.thresholdValue = thresholdValue;
        this.alertStatus = alertStatus;
    }

    public Long getAlertId() { return alertId; }
    public void setAlertId(Long alertId) { this.alertId = alertId; }
    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public Double getThresholdValue() { return thresholdValue; }
    public void setThresholdValue(Double thresholdValue) { this.thresholdValue = thresholdValue; }
    public AlertStatus getAlertStatus() { return alertStatus; }
    public void setAlertStatus(AlertStatus alertStatus) { this.alertStatus = alertStatus; }
    public Double getTriggeredValue() { return triggeredValue; }
    public void setTriggeredValue(Double triggeredValue) { this.triggeredValue = triggeredValue; }
    public LocalDateTime getTriggeredAt() { return triggeredAt; }
    public void setTriggeredAt(LocalDateTime triggeredAt) { this.triggeredAt = triggeredAt; }
}
