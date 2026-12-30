package com.dersommer.finradar.tools;

import com.dersommer.finradar.dto.DashboardPanelDto;
import java.util.List;

import com.dersommer.finradar.service.DashboardService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

/**
 * Local Spring AI {@code @Tool} methods allowing the Agent to add, remove, and inspect
 * panels on the Fin Radar dashboard (changes are pushed live to React via SSE).
 */
@Service
public class DashboardTools {

    private final DashboardService dashboardService;

    public DashboardTools(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Tool(description = "List all financial instruments currently displayed on the Fin Radar dashboard")
    public List<DashboardPanelDto> listDashboardPanels() {
        return dashboardService.getActivePanels();
    }

    @Tool(description = "Add or activate a financial instrument card on the Fin Radar dashboard")
    public DashboardPanelDto addDashboardPanel(
            @ToolParam(description = "Unique uppercase symbol, e.g. SELIC, CDI, IPCA, PETR4, BRL_USD")
            String symbol,
            @ToolParam(description = "Human-readable panel title, e.g. 'CDI Rate (Brazil)' or 'Petrobras (PETR4)'")
            String displayName,
            @ToolParam(description = "Category: MACRO_BR, STOCK_B3, FX, or CRYPTO")
            String category,
            @ToolParam(description = "Data source API: BRASIL_API, BRAPI_DEV, FRANKFURTER, or COINGECKO")
            String sourceApi,
            @ToolParam(description = "Display unit, e.g. '% p.a.', 'BRL', 'USD'")
            String unit) {
        return dashboardService.addOrActivateInstrument(symbol, displayName, category, sourceApi, unit);
    }

    @Tool(description = "Remove (deactivate) an instrument panel from the Fin Radar dashboard by its symbol")
    public String removeDashboardPanel(
            @ToolParam(description = "Instrument symbol to remove, e.g. SELIC, IPCA, PETR4, BRL_USD")
            String symbol) {
        boolean removed = dashboardService.removeInstrument(symbol);
        return removed
                ? "Removed " + symbol.trim().toUpperCase() + " from the dashboard."
                : "Instrument " + symbol.trim().toUpperCase() + " was not found on the dashboard.";
    }
}
