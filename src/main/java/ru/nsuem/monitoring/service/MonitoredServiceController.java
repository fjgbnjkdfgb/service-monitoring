package ru.nsuem.monitoring.service;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.nsuem.monitoring.check.AvailabilityReport;
import ru.nsuem.monitoring.check.CheckResponse;
import ru.nsuem.monitoring.check.CheckSource;
import ru.nsuem.monitoring.check.DowntimePeriod;
import ru.nsuem.monitoring.check.MonitoringService;
import ru.nsuem.monitoring.common.PeriodRange;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/services")
public class MonitoredServiceController {

    private final MonitoredServiceService serviceService;
    private final MonitoringService monitoringService;

    public MonitoredServiceController(MonitoredServiceService serviceService, MonitoringService monitoringService) {
        this.serviceService = serviceService;
        this.monitoringService = monitoringService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceResponse create(@Valid @RequestBody ServiceRequest request) {
        return serviceService.create(request);
    }

    @GetMapping
    public List<ServiceResponse> list() {
        return serviceService.list();
    }

    @GetMapping("/{id}")
    public ServiceResponse getById(@PathVariable Long id) {
        return serviceService.getById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ServiceResponse update(@PathVariable Long id, @Valid @RequestBody ServiceRequest request) {
        return serviceService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        serviceService.delete(id);
    }

    @PostMapping("/{id}/check-now")
    @PreAuthorize("hasRole('ADMIN')")
    public CheckResponse checkNow(@PathVariable Long id) {
        return CheckResponse.from(monitoringService.checkNow(serviceService.getOrThrow(id), CheckSource.MANUAL));
    }

    @GetMapping("/{id}/availability")
    public AvailabilityReport availability(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return monitoringService.availability(id, PeriodRange.resolve(from, to));
    }

    @GetMapping("/{id}/downtime")
    public List<DowntimePeriod> downtime(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return monitoringService.downtime(id, PeriodRange.resolve(from, to));
    }

    @GetMapping("/{id}/checks")
    public Page<CheckResponse> checks(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        if (page < 0 || size < 1 || size > 500) {
            throw new IllegalArgumentException("Некорректные параметры пагинации: page должен быть от 0, size — от 1 до 500");
        }
        var pageable = PageRequest.of(page, size);
        return monitoringService.checks(id, PeriodRange.resolve(from, to), pageable);
    }
}
