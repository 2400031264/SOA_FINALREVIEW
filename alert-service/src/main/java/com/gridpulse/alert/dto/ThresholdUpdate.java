package com.gridpulse.alert.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ThresholdUpdate(@NotNull @Positive Double thresholdValue) { }
