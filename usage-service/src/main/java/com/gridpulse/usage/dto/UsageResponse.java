package com.gridpulse.usage.dto;

import com.gridpulse.usage.model.UsageRecord;
import java.time.LocalDateTime;

public record UsageResponse(Long usageId, Long meterId, Double consumptionUnits, LocalDateTime timestamp,
                            boolean alertTriggered) {
    public static UsageResponse from(UsageRecord u, boolean alertTriggered) {
        return new UsageResponse(u.getUsageId(), u.getMeterId(), u.getConsumptionUnits(), u.getTimestamp(), alertTriggered);
    }
}
