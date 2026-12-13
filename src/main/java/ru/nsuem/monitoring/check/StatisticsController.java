package ru.nsuem.monitoring.check;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.nsuem.monitoring.common.PeriodRange;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    private final MonitoringService monitoringService;

    public StatisticsController(MonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @GetMapping
    public OverallStatistics overview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return monitoringService.overview(PeriodRange.resolve(from, to));
    }
}
