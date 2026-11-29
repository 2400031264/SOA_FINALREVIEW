package com.gridpulse.meter.config;

import com.gridpulse.meter.model.Meter;
import com.gridpulse.meter.model.MeterStatus;
import com.gridpulse.meter.repository.MeterRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Seeds demo meters when the table is empty (user ids match auth-service demo users: john=2, priya=3). */
@Component
public class DataSeeder implements CommandLineRunner {
    private final MeterRepository repo;

    public DataSeeder(MeterRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return;
        repo.saveAll(List.of(
                new Meter(2L, "Residence - Block A, Vijayawada", MeterStatus.ACTIVE),
                new Meter(2L, "Residence - Block B, Vijayawada", MeterStatus.ACTIVE),
                new Meter(3L, "Industrial Unit - Plant 1, Guntur", MeterStatus.ACTIVE)));
    }
}
