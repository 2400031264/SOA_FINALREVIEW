package com.gridpulse.usage.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDateTime;

public record UsageRequest(
        @NotNull Long meterId,
        @NotNull @PositiveOrZero Double consumptionUnits,
        LocalDateTime timestamp) { }
