package com.dersommer.finradar.worker;

import com.dersommer.finradar.domain.TrackedInstrument;
import com.dersommer.finradar.repository.TrackedInstrumentRepository;
import com.dersommer.finradar.service.DashboardService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Background worker skeleton that runs every 10 minutes to refresh active dashboard panels
 * (staying comfortably within free API tiers).
 *
 * <p>Learning TODOs:
 * <ul>
 *   <li>Fetch live rates via your MCP client ({@code mcp-market-server}) grouped by {@code sourceApi}
 *       (remember to batch CoinGecko symbols into one call per cycle to avoid rate limits).</li>
 *   <li>Persist each reading via {@link DashboardService#recordSnapshot}, which also pushes
 *       live SSE updates to the React dashboard.</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "app.worker.enabled", havingValue = "true", matchIfMissing = true)
public class MarketPollingWorker {

    private static final Logger log = LoggerFactory.getLogger(MarketPollingWorker.class);

    private final TrackedInstrumentRepository instrumentRepository;
    @SuppressWarnings("unused")
    private final DashboardService dashboardService;

    public MarketPollingWorker(
            TrackedInstrumentRepository instrumentRepository,
            DashboardService dashboardService) {
        this.instrumentRepository = instrumentRepository;
        this.dashboardService = dashboardService;
    }

    // Scheduling removed — invoke on demand or run via a Kubernetes CronJob.
    public void pollTrackedInstruments() {
        List<TrackedInstrument> activeInstruments = instrumentRepository.findByActiveTrueOrderByCreatedAtAsc();
        if (activeInstruments.isEmpty()) {
            return;
        }

        // TODO (Learning Goal): Replace this log line with MCP Client calls to mcp-market-server
        // and call dashboardService.recordSnapshot(instrument, value, change24h) for each result.
        log.debug("Background worker tick: {} active tracked instrument(s) awaiting MCP implementation",
                activeInstruments.size());
    }
}
