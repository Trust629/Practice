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
        name = "trend_metrics",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_trend_metrics_asset_source_period",
                columnNames = {"asset_id", "source_id", "interval_name", "period_start", "period_end"}
        )
)
public class TrendMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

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

    @Column(name = "start_price", precision = 38, scale = 18)
    private BigDecimal startPrice;

    @Column(name = "end_price", precision = 38, scale = 18)
    private BigDecimal endPrice;

    @Column(name = "absolute_change", precision = 38, scale = 18)
    private BigDecimal absoluteChange;

    @Column(name = "percentage_change", precision = 38, scale = 18)
    private BigDecimal percentageChange;

    @Column(name = "average_close_price", precision = 38, scale = 18)
    private BigDecimal averageClosePrice;

    @Column(name = "linear_regression_slope", precision = 38, scale = 18)
    private BigDecimal linearRegressionSlope;

    @Column(name = "trend_strength", precision = 38, scale = 18)
    private BigDecimal trendStrength;

    @Column(name = "trend_direction", nullable = false, length = 40)
    private String trendDirection;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt;

    public Long getId() {
        return id;
    }

    public Asset getAsset() {
        return asset;
    }

    public void setAsset(Asset asset) {
        this.asset = asset;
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

    public BigDecimal getStartPrice() {
        return startPrice;
    }

    public void setStartPrice(BigDecimal startPrice) {
        this.startPrice = startPrice;
    }

    public BigDecimal getEndPrice() {
        return endPrice;
    }

    public void setEndPrice(BigDecimal endPrice) {
        this.endPrice = endPrice;
    }

    public BigDecimal getAbsoluteChange() {
        return absoluteChange;
    }

    public void setAbsoluteChange(BigDecimal absoluteChange) {
        this.absoluteChange = absoluteChange;
    }

    public BigDecimal getPercentageChange() {
        return percentageChange;
    }

    public void setPercentageChange(BigDecimal percentageChange) {
        this.percentageChange = percentageChange;
    }

    public BigDecimal getAverageClosePrice() {
        return averageClosePrice;
    }

    public void setAverageClosePrice(BigDecimal averageClosePrice) {
        this.averageClosePrice = averageClosePrice;
    }

    public BigDecimal getLinearRegressionSlope() {
        return linearRegressionSlope;
    }

    public void setLinearRegressionSlope(BigDecimal linearRegressionSlope) {
        this.linearRegressionSlope = linearRegressionSlope;
    }

    public BigDecimal getTrendStrength() {
        return trendStrength;
    }

    public void setTrendStrength(BigDecimal trendStrength) {
        this.trendStrength = trendStrength;
    }

    public String getTrendDirection() {
        return trendDirection;
    }

    public void setTrendDirection(String trendDirection) {
        this.trendDirection = trendDirection;
    }

    public Instant getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(Instant calculatedAt) {
        this.calculatedAt = calculatedAt;
    }
}
