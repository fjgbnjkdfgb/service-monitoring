package ru.nsuem.monitoring.check;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record AvailabilityReport(
        Long serviceId,
        String serviceName,
        LocalDateTime from,
        LocalDateTime to,
        long totalChecks,
        long upChecks,
        long downChecks,
        double availabilityPercent,
        List<DowntimePeriod> downtimePeriods,
        Map<String, Long> errorCounts
) {
}
