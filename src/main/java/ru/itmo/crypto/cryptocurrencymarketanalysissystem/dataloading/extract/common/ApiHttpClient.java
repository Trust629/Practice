package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.common;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.exception.DataLoadingException;

@Component
public class ApiHttpClient {

    private final HttpClient httpClient;
    private final JsonMapper jsonMapper;
    private final DataLoadingProperties properties;

    public ApiHttpClient(HttpClient httpClient, JsonMapper jsonMapper, DataLoadingProperties properties) {
        this.httpClient = httpClient;
        this.jsonMapper = jsonMapper;
        this.properties = properties;
    }

    public JsonNode getJson(URI uri) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(properties.getRequestTimeout())
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            validateResponse(uri, response);
            return jsonMapper.readTree(response.body());
        } catch (JacksonException exception) {
            throw new DataLoadingException("Bad JSON from " + uri, exception);
        } catch (IOException exception) {
            throw new DataLoadingException("Can not load " + uri, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DataLoadingException("Data loading request was interrupted: " + uri, exception);
        }
    }

    private void validateResponse(URI uri, HttpResponse<String> response) {
        int statusCode = response.statusCode();
        if (statusCode < 200 || statusCode >= 300) {
            throw new DataLoadingException(
                    "API request failed with status " + statusCode + " for " + uri + ": " + response.body()
            );
        }
    }
}
