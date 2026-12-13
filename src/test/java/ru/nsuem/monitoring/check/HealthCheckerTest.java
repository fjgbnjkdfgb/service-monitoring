package ru.nsuem.monitoring.check;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HealthCheckerTest {

    private final HealthChecker checker = new HealthChecker(new ObjectMapper(), 3000);

    @Test
    void upStatusIsAvailable() {
        HealthResult result = checker.interpret(200, "{\"status\":\"UP\"}", 12);

        assertEquals(CheckStatus.UP, result.status());
        assertEquals(200, result.httpStatus());
        assertNull(result.errorType());
        assertNull(result.errorMessage());
    }

    @Test
    void actuatorResponseWithComponentsIsAvailable() {
        String body = "{\"components\":{\"db\":{\"status\":\"UP\"}},\"status\":\"UP\"}";

        HealthResult result = checker.interpret(200, body, 30);

        assertEquals(CheckStatus.UP, result.status());
    }

    @Test
    void downStatusIsUnavailable() {
        HealthResult result = checker.interpret(200, "{\"status\":\"DOWN\"}", 9);

        assertEquals(CheckStatus.DOWN, result.status());
        assertEquals(ErrorType.STATUS_DOWN, result.errorType());
        assertTrue(result.errorMessage().contains("DOWN"));
    }

    @Test
    void outOfServiceStatusIsUnavailable() {
        HealthResult result = checker.interpret(503, "{\"status\":\"OUT_OF_SERVICE\"}", 9);

        assertEquals(CheckStatus.DOWN, result.status());
        assertEquals(ErrorType.HTTP_ERROR, result.errorType());
        assertEquals(503, result.httpStatus());
    }

    @Test
    void nonJsonResponseIsInvalid() {
        HealthResult result = checker.interpret(200, "OK", 4);

        assertEquals(CheckStatus.DOWN, result.status());
        assertEquals(ErrorType.INVALID_RESPONSE, result.errorType());
    }

    @Test
    void missingStatusFieldIsInvalid() {
        HealthResult result = checker.interpret(200, "{\"details\":{}}", 4);

        assertEquals(CheckStatus.DOWN, result.status());
        assertEquals(ErrorType.INVALID_RESPONSE, result.errorType());
    }

    @Test
    void emptyResponseIsInvalid() {
        HealthResult result = checker.interpret(200, "", 4);

        assertEquals(ErrorType.INVALID_RESPONSE, result.errorType());
    }

    @Test
    void connectionRefusedIsClassified() {
        Throwable error = new IOException("connect failed", new ConnectException("Connection refused"));

        assertEquals(ErrorType.CONNECTION_REFUSED, HealthChecker.classify(error));
    }

    @Test
    void timeoutIsClassified() {
        Throwable error = new IOException("request timed out", new SocketTimeoutException("Read timed out"));

        assertEquals(ErrorType.TIMEOUT, HealthChecker.classify(error));
    }

    @Test
    void closedChannelMessageIsReadable() {
        Throwable error = new IOException("send failed", new java.nio.channels.ClosedChannelException());

        assertEquals("Канал соединения закрыт до получения ответа (сервис недоступен)", HealthChecker.describe(error));
    }

    @Test
    void unknownHostIsClassified() {
        Throwable error = new IOException("unknown host", new UnknownHostException("no.such.host"));

        assertEquals(ErrorType.UNKNOWN_HOST, HealthChecker.classify(error));
    }
}
