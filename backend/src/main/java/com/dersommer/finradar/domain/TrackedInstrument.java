package com.dersommer.finradar.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "tracked_instrument")
public class TrackedInstrument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String symbol;

    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    @Column(nullable = false, length = 32)
    private String category;

    @Column(name = "source_api", nullable = false, length = 32)
    private String sourceApi;

    @Column(nullable = false, length = 16)
    private String unit;

    @Column(name = "poll_interval_seconds", nullable = false)
    private int pollIntervalSeconds = 600;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected TrackedInstrument() {
    }

    public TrackedInstrument(
            String symbol,
            String displayName,
            String category,
            String sourceApi,
            String unit,
            int pollIntervalSeconds) {
        this.symbol = symbol;
        this.displayName = displayName;
        this.category = category;
        this.sourceApi = sourceApi;
        this.unit = unit;
        this.pollIntervalSeconds = pollIntervalSeconds;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCategory() {
        return category;
    }

    public String getSourceApi() {
        return sourceApi;
    }

    public String getUnit() {
        return unit;
    }

    public int getPollIntervalSeconds() {
        return pollIntervalSeconds;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
