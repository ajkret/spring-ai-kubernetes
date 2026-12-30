package com.dersommer.finradar.service;

import com.dersommer.finradar.dto.DashboardPanelDto;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class DashboardStreamService {

    private static final Logger log = LoggerFactory.getLogger(DashboardStreamService.class);
    private static final long SSE_TIMEOUT_MS = 0L; // Managed via periodic heartbeats

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe(List<DashboardPanelDto> initialPanels) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(ex -> emitters.remove(emitter));

        try {
            emitter.send(SseEmitter.event()
                    .name("dashboard-snapshot")
                    .data(initialPanels));
        } catch (IOException ex) {
            emitters.remove(emitter);
            log.debug("Failed to send initial SSE snapshot", ex);
        }
        return emitter;
    }

    public void broadcastPanels(String eventName, List<DashboardPanelDto> panels) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventName)
                        .data(panels));
            } catch (IOException ex) {
                emitters.remove(emitter);
            }
        }
    }

    public void sendHeartbeat() {
        if (emitters.isEmpty()) {
            return;
        }
        Map<String, String> payload = Map.of("ts", Instant.now().toString());
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("heartbeat")
                        .data(payload));
            } catch (IOException ex) {
                emitters.remove(emitter);
            }
        }
    }
}
