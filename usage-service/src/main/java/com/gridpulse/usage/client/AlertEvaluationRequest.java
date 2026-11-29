package com.gridpulse.usage.client;

import java.time.LocalDateTime;

public record AlertEvaluationRequest(Long meterId, Double consumptionUnits, LocalDateTime timestamp) { }
