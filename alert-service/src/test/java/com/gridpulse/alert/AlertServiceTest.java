package com.gridpulse.alert;

import com.gridpulse.alert.client.MeterClient;
import com.gridpulse.alert.client.MeterDto;
import com.gridpulse.alert.dto.AlertRequest;
import com.gridpulse.alert.dto.EvaluationRequest;
import com.gridpulse.alert.dto.EvaluationResponse;
import com.gridpulse.alert.model.Alert;
import com.gridpulse.alert.model.AlertStatus;
import com.gridpulse.alert.repository.AlertRepository;
import com.gridpulse.alert.service.AlertService;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AlertServiceTest {

    @Mock AlertRepository repo;
    @Mock MeterClient meterClient;
    AlertService service;

    @BeforeEach
    void setUp() {
        service = new AlertService(repo, meterClient, 500.0);
        when(meterClient.getMeter(1L)).thenReturn(new MeterDto(1L, 2L, "Home", "ACTIVE"));
        when(repo.save(any(Alert.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void breachedRuleBecomesTriggered() {
        Alert rule = new Alert(1L, 100.0, AlertStatus.ACTIVE);
        when(repo.findByMeterIdAndAlertStatusAndThresholdValueLessThan(1L, AlertStatus.ACTIVE, 150.0))
                .thenReturn(List.of(rule));

        EvaluationResponse r = service.evaluate(new EvaluationRequest(1L, 150.0, null));

        assertThat(r.breached()).isTrue();
        assertThat(r.triggeredCount()).isEqualTo(1);
        assertThat(rule.getAlertStatus()).isEqualTo(AlertStatus.TRIGGERED);
        assertThat(rule.getTriggeredValue()).isEqualTo(150.0);
    }

    @Test
    void noBreachWhenBelowThreshold() {
        when(repo.findByMeterIdAndAlertStatusAndThresholdValueLessThan(1L, AlertStatus.ACTIVE, 50.0))
                .thenReturn(List.of());
        when(repo.existsByMeterId(1L)).thenReturn(true);

        EvaluationResponse r = service.evaluate(new EvaluationRequest(1L, 50.0, null));

        assertThat(r.breached()).isFalse();
        verify(repo, never()).save(any());
    }

    @Test
    void defaultThresholdAppliesWhenMeterHasNoRule() {
        when(repo.findByMeterIdAndAlertStatusAndThresholdValueLessThan(any(), any(), any())).thenReturn(List.of());
        when(repo.existsByMeterId(1L)).thenReturn(false);

        EvaluationResponse r = service.evaluate(new EvaluationRequest(1L, 800.0, null));

        assertThat(r.breached()).isTrue();
        verify(repo).save(any(Alert.class));
    }

    @Test
    void createRejectsUnknownMeter() {
        when(meterClient.getMeter(42L)).thenThrow(mock(FeignException.NotFound.class));
        assertThatThrownBy(() -> service.create(new AlertRequest(42L, 100.0)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void updatingThresholdRearmsAlert() {
        Alert a = new Alert(1L, 100.0, AlertStatus.TRIGGERED);
        when(repo.findById(5L)).thenReturn(java.util.Optional.of(a));
        Alert updated = service.updateThreshold(5L, 300.0);
        assertThat(updated.getAlertStatus()).isEqualTo(AlertStatus.ACTIVE);
        assertThat(updated.getThresholdValue()).isEqualTo(300.0);
    }
}
