package com.dersommer.finradar.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "rate_snapshot")
public class RateSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instrument_id", nullable = false)
    private TrackedInstrument instrument;

    @Column(name = "rate_value", nullable = false, precision = 20, scale = 6)
    private BigDecimal rateValue;

    @Column(name = "change_24h", precision = 10, scale = 4)
    private BigDecimal change24h;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    protected RateSnapshot() {
    }

    public RateSnapshot(TrackedInstrument instrument, BigDecimal rateValue, BigDecimal change24h, Instant recordedAt) {
        this.instrument = instrument;
        this.rateValue = rateValue;
        this.change24h = change24h;
        this.recordedAt = recordedAt != null ? recordedAt : Instant.now();
    }

    public Long getId() {
        return id;
    }

    public TrackedInstrument getInstrument() {
        return instrument;
    }

    public BigDecimal getRateValue() {
        return rateValue;
    }

    public BigDecimal getChange24h() {
        return change24h;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
