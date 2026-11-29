package com.gridpulse.usage.dto;

import java.time.LocalDateTime;

public record UsageReport(Long meterId, Double totalUnits, Double averageUnits, Double peakUnits,
                          Long readingCount, LocalDateTime from, LocalDateTime to) { }
