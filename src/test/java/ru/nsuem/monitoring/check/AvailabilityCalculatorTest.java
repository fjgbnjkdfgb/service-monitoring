package ru.nsuem.monitoring.check;

import org.junit.jupiter.api.Test;
import ru.nsuem.monitoring.service.MonitoredService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvailabilityCalculatorTest {

    private final MonitoredService service = new MonitoredService("demo", "http://localhost:9000/actuator/health", null, true);
    private final LocalDateTime base = LocalDateTime.of(2026, 12, 13, 10, 0, 0);

    private AvailabilityCheck up(int secondsOffset) {
        return new AvailabilityCheck(service, base.plusSeconds(secondsOffset), CheckStatus.UP, 200, 15, null, null);
    }

    private AvailabilityCheck down(int secondsOffset, ErrorType errorType) {
        return new AvailabilityCheck(service, base.plusSeconds(secondsOffset), CheckStatus.DOWN, null, 3000, errorType, "ошибка");
    }

    @Test
    void periodsMergeConsecutiveDownChecks() {
        List<AvailabilityCheck> checks = List.of(
                up(0),
                down(30, ErrorType.TIMEOUT),
                down(60, ErrorType.CONNECTION_REFUSED),
                down(90, ErrorType.CONNECTION_REFUSED),
                up(120),
                down(150, ErrorType.STATUS_DOWN)
        );

        List<DowntimePeriod> periods = AvailabilityCalculator.downtimePeriods(checks);

        assertEquals(2, periods.size());

        DowntimePeriod first = periods.get(0);
        assertEquals(base.plusSeconds(30), first.start());
        assertEquals(base.plusSeconds(120), first.end());
        assertEquals(90, first.durationSeconds());
        assertFalse(first.ongoing());
        assertEquals(3, first.checks());
        assertEquals(List.of("TIMEOUT", "CONNECTION_REFUSED"), first.errorTypes());

        DowntimePeriod second = periods.get(1);
        assertEquals(base.plusSeconds(150), second.start());
        assertEquals(base.plusSeconds(150), second.end());
        assertEquals(0, second.durationSeconds());
        assertTrue(second.ongoing());
        assertEquals(1, second.checks());
    }

    @Test
    void noDownChecksMeansNoPeriods() {
        assertTrue(AvailabilityCalculator.downtimePeriods(List.of(up(0), up(30))).isEmpty());
        assertTrue(AvailabilityCalculator.downtimePeriods(List.of()).isEmpty());
    }

    @Test
    void percentIsRoundedToTwoDigits() {
        assertEquals(60.0, AvailabilityCalculator.availabilityPercent(3, 5));
        assertEquals(66.67, AvailabilityCalculator.availabilityPercent(2, 3));
        assertEquals(100.0, AvailabilityCalculator.availabilityPercent(4, 4));
        assertEquals(0.0, AvailabilityCalculator.availabilityPercent(0, 0));
    }

    @Test
    void errorCountsAreGroupedByType() {
        List<AvailabilityCheck> checks = List.of(
                up(0),
                down(30, ErrorType.TIMEOUT),
                down(60, ErrorType.TIMEOUT),
                down(90, ErrorType.HTTP_ERROR)
        );

        Map<String, Long> counts = AvailabilityCalculator.errorCounts(checks);

        assertEquals(Map.of("TIMEOUT", 2L, "HTTP_ERROR", 1L), counts);
    }
}
