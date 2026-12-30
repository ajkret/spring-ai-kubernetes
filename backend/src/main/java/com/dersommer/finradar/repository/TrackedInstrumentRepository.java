package com.dersommer.finradar.repository;

import com.dersommer.finradar.domain.TrackedInstrument;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackedInstrumentRepository extends JpaRepository<TrackedInstrument, Long> {

    List<TrackedInstrument> findByActiveTrueOrderByCreatedAtAsc();

    Optional<TrackedInstrument> findBySymbolIgnoreCase(String symbol);
}
