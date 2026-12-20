package ru.nsuem.monitoring.check;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.nsuem.monitoring.common.PeriodRange;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/db-reports")
public class DatabaseReportController {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseReportController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/availability")
    public Map<String, Object> availability(
            @RequestParam Long serviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        PeriodRange range = PeriodRange.resolve(from, to);
        BigDecimal percent = jdbcTemplate.queryForObject(
                "SELECT calc_availability_percent(?, ?, ?)",
                BigDecimal.class,
                serviceId,
                toUtcTimestamp(range.from()),
                toUtcTimestamp(range.to()));
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("serviceId", serviceId);
        response.put("from", range.from());
        response.put("to", range.to());
        response.put("availabilityPercent", percent);
        return response;
    }

    @GetMapping("/service-status")
    public List<Map<String, Object>> serviceStatus() {
        return jdbcTemplate.queryForList("SELECT * FROM v_service_status ORDER BY service_name");
    }

    @GetMapping("/downtime-periods")
    public List<Map<String, Object>> downtimePeriods() {
        return jdbcTemplate.queryForList("SELECT * FROM v_downtime_periods ORDER BY start_at DESC");
    }

    @GetMapping("/checks-invoker")
    public List<Map<String, Object>> checksThroughInvokerView() {
        return jdbcTemplate.queryForList("SELECT * FROM v_checks_security_invoker ORDER BY checked_at DESC LIMIT 20");
    }

    private Timestamp toUtcTimestamp(LocalDateTime localDateTime) {
        LocalDateTime utc = localDateTime
                .atZone(ZoneId.systemDefault())
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
        return Timestamp.valueOf(utc);
    }
}
