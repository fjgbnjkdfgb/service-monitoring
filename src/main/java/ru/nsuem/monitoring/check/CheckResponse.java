package ru.nsuem.monitoring.check;

import java.time.LocalDateTime;

public record CheckResponse(
        Long id,
        Long serviceId,
        LocalDateTime checkedAt,
        String status,
        Integer httpStatus,
        long responseTimeMs,
        String errorType,
        String errorMessage,
        String checkSource,
        String errorReason
) {

    public static CheckResponse from(AvailabilityCheck check) {
        return new CheckResponse(
                check.getId(),
                check.getService().getId(),
                check.getCheckedAt(),
                check.getStatus().name(),
                check.getHttpStatus(),
                check.getResponseTimeMs(),
                check.getErrorType() == null ? null : check.getErrorType().name(),
                check.getErrorMessage(),
                check.getCheckSource().name(),
                check.getErrorReason()
        );
    }
}
