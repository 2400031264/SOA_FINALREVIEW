package com.gridpulse.meter;

import com.gridpulse.meter.dto.MeterRequest;
import com.gridpulse.meter.model.Meter;
import com.gridpulse.meter.model.MeterStatus;
import com.gridpulse.meter.repository.MeterRepository;
import com.gridpulse.meter.service.MeterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeterServiceTest {

    @Mock MeterRepository repo;
    @InjectMocks MeterService service;

    @Test
    void createDefaultsStatusToActive() {
        when(repo.save(any(Meter.class))).thenAnswer(i -> i.getArgument(0));
        Meter m = service.create(new MeterRequest(5L, "Site A", null));
        assertThat(m.getStatus()).isEqualTo(MeterStatus.ACTIVE);
        assertThat(m.getUserId()).isEqualTo(5L);
    }

    @Test
    void getByIdThrows404WhenMissing() {
        when(repo.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void updateStatusPersistsChange() {
        Meter existing = new Meter(1L, "Site", MeterStatus.ACTIVE);
        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.save(existing)).thenReturn(existing);
        Meter updated = service.updateStatus(1L, MeterStatus.FAULTY);
        assertThat(updated.getStatus()).isEqualTo(MeterStatus.FAULTY);
        verify(repo).save(existing);
    }

    @Test
    void deleteRemovesMeter() {
        Meter existing = new Meter(1L, "Site", MeterStatus.ACTIVE);
        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        service.delete(1L);
        verify(repo).delete(existing);
    }
}
