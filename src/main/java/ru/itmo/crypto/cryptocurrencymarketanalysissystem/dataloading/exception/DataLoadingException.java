package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.exception;

public class DataLoadingException extends RuntimeException {

    public DataLoadingException(String message) {
        super(message);
    }

    public DataLoadingException(String message, Throwable cause) {
        super(message, cause);
    }
}
