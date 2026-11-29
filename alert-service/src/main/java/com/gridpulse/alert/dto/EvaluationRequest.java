package com.gridpulse.alert.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDateTime;

public record EvaluationRequest(@NotNull Long meterId, @NotNull @PositiveOrZero Double consumptionUnits,
                                LocalDateTime timestamp) { }
