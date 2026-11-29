package com.gridpulse.usage.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "meter_usage", indexes = @Index(name = "idx_usage_meter_ts", columnList = "meter_id,timestamp"))
public class UsageRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "usage_id")
    private Long usageId;

    @Column(name = "meter_id", nullable = false)
    private Long meterId;

    @Column(name = "consumption_units", nullable = false)
    private Double consumptionUnits;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    public UsageRecord() { }

    public UsageRecord(Long meterId, Double consumptionUnits, LocalDateTime timestamp) {
        this.meterId = meterId;
        this.consumptionUnits = consumptionUnits;
        this.timestamp = timestamp;
    }

    public Long getUsageId() { return usageId; }
    public void setUsageId(Long usageId) { this.usageId = usageId; }
    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public Double getConsumptionUnits() { return consumptionUnits; }
    public void setConsumptionUnits(Double consumptionUnits) { this.consumptionUnits = consumptionUnits; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
