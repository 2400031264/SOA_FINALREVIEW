package com.gridpulse.usage.repository;

import com.gridpulse.usage.dto.UsageStats;
import com.gridpulse.usage.model.UsageRecord;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface UsageRepository extends JpaRepository<UsageRecord, Long> {

    List<UsageRecord> findByMeterIdAndTimestampBetweenOrderByTimestampDesc(
            Long meterId, LocalDateTime from, LocalDateTime to, Pageable pageable);

    @Query("select new com.gridpulse.usage.dto.UsageStats("
            + "coalesce(sum(u.consumptionUnits), 0.0), coalesce(avg(u.consumptionUnits), 0.0), "
            + "coalesce(max(u.consumptionUnits), 0.0), count(u)) "
            + "from UsageRecord u where u.meterId = :meterId and u.timestamp between :from and :to")
    UsageStats stats(@Param("meterId") Long meterId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
