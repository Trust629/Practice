package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "correlation_metrics",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_correlation_metrics_assets_source_period",
                columnNames = {
                        "base_asset_id",
                        "compared_asset_id",
                        "source_id",
                        "interval_name",
                        "period_start",
                        "period_end"
                }
        )
)
public class CorrelationMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "base_asset_id", nullable = false)
    private Asset baseAsset;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compared_asset_id", nullable = false)
    private Asset comparedAsset;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id", nullable = false)
    private DataSource source;

    @Column(name = "interval_name", nullable = false, length = 10)
    private String interval;

    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    @Column(name = "observations_count", nullable = false)
    private int observationsCount;

    @Column(name = "correlation_coefficient", precision = 38, scale = 18)
    private BigDecimal correlationCoefficient;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt;

    public Long getId() {
        return id;
    }

    public Asset getBaseAsset() {
        return baseAsset;
    }

    public void setBaseAsset(Asset baseAsset) {
        this.baseAsset = baseAsset;
    }

    public Asset getComparedAsset() {
        return comparedAsset;
    }

    public void setComparedAsset(Asset comparedAsset) {
        this.comparedAsset = comparedAsset;
    }

    public DataSource getSource() {
        return source;
    }

    public void setSource(DataSource source) {
        this.source = source;
    }

    public String getInterval() {
        return interval;
    }

    public void setInterval(String interval) {
        this.interval = interval;
    }

    public Instant getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(Instant periodStart) {
        this.periodStart = periodStart;
    }

    public Instant getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(Instant periodEnd) {
        this.periodEnd = periodEnd;
    }

    public int getObservationsCount() {
        return observationsCount;
    }

    public void setObservationsCount(int observationsCount) {
        this.observationsCount = observationsCount;
    }

    public BigDecimal getCorrelationCoefficient() {
        return correlationCoefficient;
    }

    public void setCorrelationCoefficient(BigDecimal correlationCoefficient) {
        this.correlationCoefficient = correlationCoefficient;
    }

    public Instant getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(Instant calculatedAt) {
        this.calculatedAt = calculatedAt;
    }
}
