package ru.nsuem.monitoring.check;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.net.ssl.SSLException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class HealthChecker {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final long timeoutMs;

    public HealthChecker(ObjectMapper objectMapper, @Value("${monitoring.timeout-ms:3000}") long timeoutMs) {
        this.objectMapper = objectMapper;
        this.timeoutMs = timeoutMs;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();
    }

    public HealthResult check(String url) {
        long startedAt = System.nanoTime();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return interpret(response.statusCode(), response.body(), elapsedMs(startedAt));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return failed(null, elapsedMs(startedAt), ErrorType.UNKNOWN_ERROR, "Проверка прервана");
        } catch (IllegalArgumentException e) {
            return failed(null, elapsedMs(startedAt), ErrorType.INVALID_RESPONSE, truncate(e.getMessage()));
        } catch (IOException e) {
            return failed(null, elapsedMs(startedAt), classify(e), truncate(describe(e)));
        }
    }

    HealthResult interpret(int httpStatus, String body, long responseTimeMs) {
        if (httpStatus < 200 || httpStatus >= 300) {
            return failed(httpStatus, responseTimeMs, ErrorType.HTTP_ERROR, "Сервис вернул HTTP-статус " + httpStatus);
        }
        if (body == null || body.isBlank()) {
            return failed(httpStatus, responseTimeMs, ErrorType.INVALID_RESPONSE, "Пустой ответ сервиса");
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(body);
        } catch (IOException e) {
            return failed(httpStatus, responseTimeMs, ErrorType.INVALID_RESPONSE, "Ответ сервиса не является JSON");
        }
        JsonNode statusNode = root.get("status");
        if (statusNode == null || !statusNode.isTextual() || statusNode.asText().isBlank()) {
            return failed(httpStatus, responseTimeMs, ErrorType.INVALID_RESPONSE, "В ответе сервиса отсутствует текстовое поле status");
        }
        String status = statusNode.asText().trim().toUpperCase(Locale.ROOT);
        if ("UP".equals(status)) {
            return new HealthResult(CheckStatus.UP, httpStatus, responseTimeMs, null, null);
        }
        return failed(httpStatus, responseTimeMs, ErrorType.STATUS_DOWN, "Сервис вернул статус " + status);
    }

    static ErrorType classify(Throwable error) {
        List<Throwable> chain = new ArrayList<>();
        for (Throwable current = error; current != null; current = current.getCause()) {
            chain.add(current);
            if (chain.size() > 20) {
                break;
            }
        }
        for (Throwable cause : chain) {
            if (cause instanceof UnknownHostException) {
                return ErrorType.UNKNOWN_HOST;
            }
            if (cause instanceof HttpTimeoutException || cause instanceof java.net.SocketTimeoutException) {
                return ErrorType.TIMEOUT;
            }
            if (cause instanceof ConnectException) {
                return ErrorType.CONNECTION_REFUSED;
            }
            if (cause instanceof SSLException) {
                return ErrorType.SSL_ERROR;
            }
        }
        return ErrorType.UNKNOWN_ERROR;
    }

    static String describe(Throwable error) {
        Throwable current = error;
        Throwable deepest = error;
        while (current != null) {
            deepest = current;
            current = current.getCause();
        }
        String message = deepest.getMessage();
        if (message == null || message.isBlank()) {
            String mapped = switch (deepest.getClass().getSimpleName()) {
                case "ClosedChannelException" -> "Канал соединения закрыт до получения ответа (сервис недоступен)";
                case "ConnectException" -> "Соединение отклонено (сервис недоступен)";
                default -> null;
            };
            message = mapped;
        }
        if (message == null || message.isBlank()) {
            for (Throwable cause = error; cause != null && (message == null || message.isBlank()); cause = cause.getCause()) {
                message = cause.getMessage();
            }
        }
        if (message == null || message.isBlank()) {
            message = deepest.getClass().getSimpleName();
        }
        return message;
    }

    private static HealthResult failed(Integer httpStatus, long responseTimeMs, ErrorType errorType, String errorMessage) {
        return new HealthResult(CheckStatus.DOWN, httpStatus, responseTimeMs, errorType, truncate(errorMessage));
    }

    private static String truncate(String message) {
        if (message == null) {
            return null;
        }
        String trimmed = message.trim();
        return trimmed.length() > 1000 ? trimmed.substring(0, 1000) : trimmed;
    }

    private static long elapsedMs(long startedAt) {
        return Math.max(0, (System.nanoTime() - startedAt) / 1_000_000);
    }
}
