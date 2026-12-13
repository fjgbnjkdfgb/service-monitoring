package ru.nsuem.monitoring.check;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public final class AvailabilityCalculator {

    private AvailabilityCalculator() {
    }

    public static double availabilityPercent(long upChecks, long totalChecks) {
        if (totalChecks <= 0) {
            return 0.0;
        }
        double percent = (double) upChecks * 100.0 / (double) totalChecks;
        return Math.round(percent * 100.0) / 100.0;
    }

    public static Map<String, Long> errorCounts(List<AvailabilityCheck> checks) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (AvailabilityCheck check : checks) {
            if (check.getErrorType() != null) {
                counts.merge(check.getErrorType().name(), 1L, Long::sum);
            }
        }
        return counts;
    }

    public static List<DowntimePeriod> downtimePeriods(List<AvailabilityCheck> checks) {
        List<DowntimePeriod> periods = new ArrayList<>();
        LocalDateTime periodStart = null;
        LocalDateTime lastDownAt = null;
        long periodChecks = 0;
        LinkedHashSet<String> periodErrors = new LinkedHashSet<>();

        for (AvailabilityCheck check : checks) {
            if (check.getStatus() == CheckStatus.DOWN) {
                if (periodStart == null) {
                    periodStart = check.getCheckedAt();
                    periodErrors = new LinkedHashSet<>();
                    periodChecks = 0;
                }
                lastDownAt = check.getCheckedAt();
                periodChecks++;
                if (check.getErrorType() != null) {
                    periodErrors.add(check.getErrorType().name());
                }
            } else if (periodStart != null) {
                periods.add(new DowntimePeriod(
                        periodStart,
                        check.getCheckedAt(),
                        Duration.between(periodStart, check.getCheckedAt()).getSeconds(),
                        false,
                        periodChecks,
                        List.copyOf(periodErrors)
                ));
                periodStart = null;
                lastDownAt = null;
                periodChecks = 0;
                periodErrors = new LinkedHashSet<>();
            }
        }

        if (periodStart != null) {
            LocalDateTime end = lastDownAt == null ? periodStart : lastDownAt;
            periods.add(new DowntimePeriod(
                    periodStart,
                    end,
                    Duration.between(periodStart, end).getSeconds(),
                    true,
                    periodChecks,
                    List.copyOf(periodErrors)
            ));
        }
        return periods;
    }
}
