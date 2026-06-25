package ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

final class PdfFormat {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss z")
            .withZone(ZoneId.systemDefault());

    private PdfFormat() {
    }

    static String date(Instant value) {
        if (value == null) {
            return "-";
        }
        return DATE_TIME.format(value);
    }

    static String value(Object value) {
        if (value == null) {
            return "-";
        }
        return String.valueOf(value);
    }

    static String money(BigDecimal value) {
        return rounded(value, 2);
    }

    static String percentAlready(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        return rounded(value, 2) + "%";
    }

    static String ratioAsPercent(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        return rounded(value.multiply(BigDecimal.valueOf(100)), 2) + "%";
    }

    static String rounded(BigDecimal value, int scale) {
        if (value == null) {
            return "-";
        }
        return value.setScale(scale, RoundingMode.HALF_UP).toPlainString();
    }

    static String readableEventType(String eventType) {
        return switch (eventType) {
            case "PRICE_CHANGE" -> "Резкое изменение цены";
            case "PRICE_GROWTH" -> "Резкий рост цены";
            case "PRICE_DROP" -> "Резкое падение цены";
            case "VOLUME_SPIKE" -> "Всплеск объема";
            case "VOLUME_MA_SPIKE" -> "Объем выше скользящего среднего";
            case "VOLUME_IQR" -> "Выброс объема по IQR";
            case "VOLATILITY_SPIKE" -> "Необычная волатильность";
            default -> eventType;
        };
    }
}
