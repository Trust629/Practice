package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.common;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.StringJoiner;

public final class ApiUriBuilder {

    private ApiUriBuilder() {
    }

    public static URI build(String baseUrl, String path, Map<String, ?> queryParams) {
        String normalizedBaseUrl = removeTrailingSlash(baseUrl);
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        String query = buildQuery(queryParams);

        if (query.isBlank()) {
            return URI.create(normalizedBaseUrl + normalizedPath);
        }
        return URI.create(normalizedBaseUrl + normalizedPath + "?" + query);
    }

    public static String encodePathSegment(String value) {
        return encode(value).replace("+", "%20");
    }

    private static String buildQuery(Map<String, ?> queryParams) {
        StringJoiner joiner = new StringJoiner("&");
        for (Map.Entry<String, ?> entry : queryParams.entrySet()) {
            if (entry.getValue() != null) {
                joiner.add(encode(entry.getKey()) + "=" + encode(String.valueOf(entry.getValue())));
            }
        }
        return joiner.toString();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String removeTrailingSlash(String value) {
        if (value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }
}
