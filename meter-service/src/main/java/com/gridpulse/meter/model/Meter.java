package com.gridpulse.meter.model;

import jakarta.persistence.*;

@Entity
@Table(name = "meters")
public class Meter {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "meter_id")
    private Long meterId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeterStatus status = MeterStatus.ACTIVE;

    public Meter() { }

    public Meter(Long userId, String location, MeterStatus status) {
        this.userId = userId;
        this.location = location;
        this.status = status;
    }

    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public MeterStatus getStatus() { return status; }
    public void setStatus(MeterStatus status) { this.status = status; }
}
