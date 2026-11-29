package com.gridpulse.alert.dto;

import java.util.List;

public record EvaluationResponse(boolean breached, int triggeredCount, List<Long> alertIds) { }
