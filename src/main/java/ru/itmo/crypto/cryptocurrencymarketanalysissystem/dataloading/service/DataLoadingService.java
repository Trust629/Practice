package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.service;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.EtlError;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.EtlRun;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.EtlErrorRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.EtlRunRepository;

@Service
public class DataLoadingService {

    private static final String STATUS_RUNNING = "RUNNING";
    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String STATUS_FAILED = "FAILED";

    private final EtlRunRepository etlRunRepository;
    private final EtlErrorRepository etlErrorRepository;

    public DataLoadingService(
            EtlRunRepository etlRunRepository,
            EtlErrorRepository etlErrorRepository
    ) {
        this.etlRunRepository = etlRunRepository;
        this.etlErrorRepository = etlErrorRepository;
    }

    @Transactional
    public EtlRun startRun() {
        EtlRun run = new EtlRun();
        run.setStatus(STATUS_RUNNING);
        run.setStartedAt(Instant.now());
        run.setAssetsProcessed(0);
        run.setCandlesSaved(0);
        run.setMarketPointsSaved(0);
        run.setMessage("ETL run started");
        return etlRunRepository.save(run);
    }

    @Transactional
    public EtlRun completeRun(EtlRun run, int assetsProcessed, int candlesSaved, int marketPointsSaved) {
        run.setStatus(STATUS_SUCCESS);
        run.setFinishedAt(Instant.now());
        run.setAssetsProcessed(assetsProcessed);
        run.setCandlesSaved(candlesSaved);
        run.setMarketPointsSaved(marketPointsSaved);
        run.setMessage("ETL run completed successfully");
        return etlRunRepository.save(run);
    }

    @Transactional
    public EtlRun failRun(EtlRun run, Exception exception) {
        run.setStatus(STATUS_FAILED);
        run.setFinishedAt(Instant.now());
        run.setMessage(exception.getMessage());
        return etlRunRepository.save(run);
    }

    @Transactional
    public EtlError recordError(
            EtlRun run,
            DataSource source,
            String operation,
            String assetSymbol,
            Exception exception
    ) {
        EtlError error = new EtlError();
        error.setRun(run);
        error.setSource(source);
        error.setOperation(operation);
        error.setAssetSymbol(assetSymbol);
        error.setMessage(exception.getMessage());
        error.setOccurredAt(Instant.now());
        return etlErrorRepository.save(error);
    }
}
