package com.dersommer.finradar.repository;

import com.dersommer.finradar.domain.RateSnapshot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RateSnapshotRepository extends JpaRepository<RateSnapshot, Long> {

    List<RateSnapshot> findTop10ByInstrumentIdOrderByRecordedAtDesc(Long instrumentId);
}
