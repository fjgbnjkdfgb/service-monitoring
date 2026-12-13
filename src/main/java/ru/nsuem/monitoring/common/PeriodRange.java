package ru.nsuem.monitoring.common;

import java.time.LocalDateTime;

public record PeriodRange(LocalDateTime from, LocalDateTime to) {

    public static PeriodRange resolve(LocalDateTime from, LocalDateTime to) {
        LocalDateTime end = to == null ? LocalDateTime.now() : to;
        LocalDateTime start = from == null ? end.minusDays(1) : from;
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Параметр from не должен быть позже параметра to");
        }
        return new PeriodRange(start, end);
    }
}
