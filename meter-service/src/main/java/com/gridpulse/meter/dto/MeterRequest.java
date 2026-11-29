package com.gridpulse.meter.dto;

import com.gridpulse.meter.model.MeterStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MeterRequest(
        @NotNull Long userId,
        @NotBlank @Size(max = 255) String location,
        MeterStatus status) { }
