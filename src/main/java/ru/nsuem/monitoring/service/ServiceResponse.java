package ru.nsuem.monitoring.service;

import ru.nsuem.monitoring.check.AvailabilityCheck;

import java.time.LocalDateTime;

public record ServiceResponse(
        Long id,
        String name,
        String url,
        String description,
        boolean enabled,
        LocalDateTime createdAt,
        String lastStatus,
        LocalDateTime lastCheckedAt
) {

    public static ServiceResponse from(MonitoredService service, AvailabilityCheck lastCheck) {
        return new ServiceResponse(
                service.getId(),
                service.getName(),
                service.getUrl(),
                service.getDescription(),
                service.isEnabled(),
                service.getCreatedAt(),
                lastCheck == null ? null : lastCheck.getStatus().name(),
                lastCheck == null ? null : lastCheck.getCheckedAt()
        );
    }
}
