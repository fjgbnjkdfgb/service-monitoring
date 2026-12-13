package ru.nsuem.monitoring.check;

import ru.nsuem.monitoring.service.MonitoredService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record ServiceAvailability(
        Long serviceId,
        String serviceName,
        String url,
        boolean enabled,
        long totalChecks,
        long upChecks,
        long downChecks,
        double availabilityPercent,
        String lastStatus,
        LocalDateTime lastCheckedAt,
        Map<String, Long> errorCounts
) {

    public static ServiceAvailability of(MonitoredService service, List<AvailabilityCheck> checks) {
        long up = checks.stream().filter(check -> check.getStatus() == CheckStatus.UP).count();
        AvailabilityCheck last = checks.isEmpty() ? null : checks.get(checks.size() - 1);
        return new ServiceAvailability(
                service.getId(),
                service.getName(),
                service.getUrl(),
                service.isEnabled(),
                checks.size(),
                up,
                checks.size() - up,
                AvailabilityCalculator.availabilityPercent(up, checks.size()),
                last == null ? null : last.getStatus().name(),
                last == null ? null : last.getCheckedAt(),
                AvailabilityCalculator.errorCounts(checks)
        );
    }
}
