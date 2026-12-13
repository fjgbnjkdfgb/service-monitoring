package ru.nsuem.monitoring.check;

import java.time.LocalDateTime;
import java.util.List;

public record DowntimePeriod(
        LocalDateTime start,
        LocalDateTime end,
        long durationSeconds,
        boolean ongoing,
        long checks,
        List<String> errorTypes
) {
}
