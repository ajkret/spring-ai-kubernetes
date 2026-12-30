package com.dersommer.finradar.service;

import com.dersommer.finradar.domain.RateSnapshot;
import com.dersommer.finradar.domain.TrackedInstrument;
import com.dersommer.finradar.dto.DashboardPanelDto;
import com.dersommer.finradar.dto.RatePointDto;
import com.dersommer.finradar.repository.RateSnapshotRepository;
import com.dersommer.finradar.repository.TrackedInstrumentRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final TrackedInstrumentRepository instrumentRepository;
    private final RateSnapshotRepository snapshotRepository;
    private final DashboardStreamService streamService;

    public DashboardService(
            TrackedInstrumentRepository instrumentRepository,
            RateSnapshotRepository snapshotRepository,
            DashboardStreamService streamService) {
        this.instrumentRepository = instrumentRepository;
        this.snapshotRepository = snapshotRepository;
        this.streamService = streamService;
    }

    @Transactional(readOnly = true)
    public List<DashboardPanelDto> getActivePanels() {
        return instrumentRepository.findByActiveTrueOrderByCreatedAtAsc()
                .stream()
                .map(this::toPanelDto)
                .toList();
    }

    @Transactional
    public DashboardPanelDto addOrActivateInstrument(
            String symbol,
            String displayName,
            String category,
            String sourceApi,
            String unit) {
        String normalizedSymbol = symbol.trim().toUpperCase();
        TrackedInstrument instrument = instrumentRepository.findBySymbolIgnoreCase(normalizedSymbol)
                .map(existing -> {
                    existing.setActive(true);
                    return instrumentRepository.save(existing);
                })
                .orElseGet(() -> instrumentRepository.save(
                        new TrackedInstrument(normalizedSymbol, displayName, category, sourceApi, unit, 600)));

        List<DashboardPanelDto> panels = getActivePanels();
        streamService.broadcastPanels("panel-added", panels);
        return toPanelDto(instrument);
    }

    @Transactional
    public boolean removeInstrument(String symbol) {
        return instrumentRepository.findBySymbolIgnoreCase(symbol.trim())
                .map(existing -> {
                    existing.setActive(false);
                    instrumentRepository.save(existing);
                    streamService.broadcastPanels("panel-removed", getActivePanels());
                    return true;
                })
                .orElse(false);
    }

    @Transactional
    public void recordSnapshot(TrackedInstrument instrument, BigDecimal value, BigDecimal change24h) {
        snapshotRepository.save(new RateSnapshot(instrument, value, change24h, Instant.now()));
        streamService.broadcastPanels("panel-updated", getActivePanels());
    }

    private DashboardPanelDto toPanelDto(TrackedInstrument instrument) {
        List<RateSnapshot> latestDescending = snapshotRepository
                .findTop10ByInstrumentIdOrderByRecordedAtDesc(instrument.getId());

        RateSnapshot latest = latestDescending.isEmpty() ? null : latestDescending.getFirst();

        List<RatePointDto> chronologicalHistory = latestDescending.stream()
                .sorted(Comparator.comparing(RateSnapshot::getRecordedAt))
                .map(s -> new RatePointDto(s.getRateValue(), s.getChange24h(), s.getRecordedAt()))
                .toList();

        return new DashboardPanelDto(
                instrument.getId(),
                instrument.getSymbol(),
                instrument.getDisplayName(),
                instrument.getCategory(),
                instrument.getSourceApi(),
                instrument.getUnit(),
                latest != null ? latest.getRateValue() : null,
                latest != null ? latest.getChange24h() : null,
                latest != null ? latest.getRecordedAt() : null,
                chronologicalHistory);
    }
}
