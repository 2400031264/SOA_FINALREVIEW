package com.gridpulse.usage;

import com.gridpulse.usage.client.*;
import com.gridpulse.usage.dto.UsageRequest;
import com.gridpulse.usage.dto.UsageResponse;
import com.gridpulse.usage.model.UsageRecord;
import com.gridpulse.usage.repository.UsageRepository;
import com.gridpulse.usage.service.UsageService;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsageServiceTest {

    @Mock UsageRepository repo;
    @Mock MeterClient meterClient;
    @Mock AlertClient alertClient;
    @InjectMocks UsageService service;

    private MeterDto meter(String status) {
        return new MeterDto(1L, 2L, "Home", status);
    }

    @Test
    void recordsReadingAndFlagsThresholdBreach() {
        when(meterClient.getMeter(1L)).thenReturn(meter("ACTIVE"));
        when(repo.save(any(UsageRecord.class))).thenAnswer(i -> i.getArgument(0));
        when(alertClient.evaluate(any())).thenReturn(new AlertEvaluationResponse(true, 1));

        UsageResponse r = service.record(new UsageRequest(1L, 750.0, null));

        assertThat(r.alertTriggered()).isTrue();
        assertThat(r.consumptionUnits()).isEqualTo(750.0);
        assertThat(r.timestamp()).isNotNull();
        verify(repo).save(any(UsageRecord.class));
    }

    @Test
    void rejectsReadingForInactiveMeter() {
        when(meterClient.getMeter(1L)).thenReturn(meter("FAULTY"));
        assertThatThrownBy(() -> service.record(new UsageRequest(1L, 10.0, null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(repo, never()).save(any());
    }

    @Test
    void unknownMeterGives404() {
        when(meterClient.getMeter(9L)).thenThrow(mock(FeignException.NotFound.class));
        assertThatThrownBy(() -> service.record(new UsageRequest(9L, 10.0, null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void readingIsStoredEvenWhenAlertServiceIsDown() {
        when(meterClient.getMeter(1L)).thenReturn(meter("ACTIVE"));
        when(repo.save(any(UsageRecord.class))).thenAnswer(i -> i.getArgument(0));
        when(alertClient.evaluate(any())).thenThrow(new RuntimeException("alert-service down"));

        UsageResponse r = service.record(new UsageRequest(1L, 20.0, null));

        assertThat(r.alertTriggered()).isFalse();
        verify(repo).save(any(UsageRecord.class));
    }

    @Test
    void batchValidatesMeterOnceAndEvaluatesPeakOnce() {
        when(meterClient.getMeter(1L)).thenReturn(meter("ACTIVE"));
        when(repo.saveAll(any())).thenAnswer(i -> i.getArgument(0));
        when(alertClient.evaluate(any())).thenReturn(new AlertEvaluationResponse(true, 1));

        List<UsageResponse> out = service.recordBatch(List.of(
                new UsageRequest(1L, 10.0, null), new UsageRequest(1L, 900.0, null), new UsageRequest(1L, 20.0, null)));

        assertThat(out).hasSize(3);
        assertThat(out.stream().filter(UsageResponse::alertTriggered)).hasSize(1);
        verify(meterClient, times(1)).getMeter(1L);
        verify(alertClient, times(1)).evaluate(any());
    }

    @Test
    void emptyBatchIsRejected() {
        assertThatThrownBy(() -> service.recordBatch(List.of()))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void userCannotAccessAnotherUsersMeter() {
        when(meterClient.getMeter(1L)).thenReturn(meter("ACTIVE")); // owner = 2
        assertThatThrownBy(() -> service.assertAccess(1L, "USER", 3L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        service.assertAccess(1L, "USER", 2L); // owner passes
    }
}
