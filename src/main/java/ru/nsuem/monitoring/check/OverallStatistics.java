package ru.nsuem.monitoring.check;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record OverallStatistics(
        LocalDateTime from,
        LocalDateTime to,
        List<ServiceAvailability> services,
        Map<String, Long> errorCounts
) {
}
