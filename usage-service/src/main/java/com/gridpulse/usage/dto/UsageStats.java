package com.gridpulse.usage.dto;

/** Aggregate projection used by the JPQL constructor expression in UsageRepository. */
public record UsageStats(Double total, Double average, Double peak, Long count) { }
