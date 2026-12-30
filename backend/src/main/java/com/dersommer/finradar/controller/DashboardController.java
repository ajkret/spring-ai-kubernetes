package com.dersommer.finradar.controller;

import com.dersommer.finradar.dto.DashboardPanelDto;
import com.dersommer.finradar.service.DashboardService;
import com.dersommer.finradar.service.DashboardStreamService;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
public class DashboardController {

    private final DashboardService dashboardService;
    private final DashboardStreamService streamService;

    public DashboardController(
            DashboardService dashboardService,
            DashboardStreamService streamService) {
        this.dashboardService = dashboardService;
        this.streamService = streamService;
    }

    @GetMapping("/dashboard/panels")
    public List<DashboardPanelDto> getPanels() {
        return dashboardService.getActivePanels();
    }

    @GetMapping(path = "/stream/dashboard", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamDashboard() {
        return streamService.subscribe(dashboardService.getActivePanels());
    }
}
