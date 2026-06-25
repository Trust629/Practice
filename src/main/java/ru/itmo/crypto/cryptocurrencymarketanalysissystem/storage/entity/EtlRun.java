package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "etl_runs")
public class EtlRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "assets_processed", nullable = false)
    private int assetsProcessed;

    @Column(name = "candles_saved", nullable = false)
    private int candlesSaved;

    @Column(name = "market_points_saved", nullable = false)
    private int marketPointsSaved;

    @Column(columnDefinition = "TEXT")
    private String message;

    public Long getId() {
        return id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(Instant finishedAt) {
        this.finishedAt = finishedAt;
    }

    public int getAssetsProcessed() {
        return assetsProcessed;
    }

    public void setAssetsProcessed(int assetsProcessed) {
        this.assetsProcessed = assetsProcessed;
    }

    public int getCandlesSaved() {
        return candlesSaved;
    }

    public void setCandlesSaved(int candlesSaved) {
        this.candlesSaved = candlesSaved;
    }

    public int getMarketPointsSaved() {
        return marketPointsSaved;
    }

    public void setMarketPointsSaved(int marketPointsSaved) {
        this.marketPointsSaved = marketPointsSaved;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
