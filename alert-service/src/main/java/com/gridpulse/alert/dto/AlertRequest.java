package com.gridpulse.alert.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AlertRequest(@NotNull Long meterId, @NotNull @Positive Double thresholdValue) { }
