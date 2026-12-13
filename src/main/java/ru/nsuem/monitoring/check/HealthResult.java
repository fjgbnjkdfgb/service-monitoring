package ru.nsuem.monitoring.check;

public record HealthResult(CheckStatus status, Integer httpStatus, long responseTimeMs, ErrorType errorType, String errorMessage) {
}
