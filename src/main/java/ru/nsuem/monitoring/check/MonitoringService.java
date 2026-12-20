package ru.nsuem.monitoring.check;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.nsuem.monitoring.common.PeriodRange;
import ru.nsuem.monitoring.common.ResourceNotFoundException;
import ru.nsuem.monitoring.service.MonitoredService;
import ru.nsuem.monitoring.service.MonitoredServiceRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MonitoringService {

    private final MonitoredServiceRepository serviceRepository;
    private final AvailabilityCheckRepository checkRepository;
    private final HealthChecker healthChecker;

    public MonitoringService(MonitoredServiceRepository serviceRepository,
                             AvailabilityCheckRepository checkRepository,
                             HealthChecker healthChecker) {
        this.serviceRepository = serviceRepository;
        this.checkRepository = checkRepository;
        this.healthChecker = healthChecker;
    }

    @Transactional
    public AvailabilityCheck checkNow(MonitoredService service, CheckSource source) {
        HealthResult result = healthChecker.check(service.getUrl());
        AvailabilityCheck check = new AvailabilityCheck(
                service,
                LocalDateTime.now(),
                result.status(),
                result.httpStatus(),
                result.responseTimeMs(),
                result.errorType(),
                result.errorMessage(),
                source,
                result.errorType() == null ? null : result.errorType().title()
        );
        return checkRepository.save(check);
    }

    @Transactional
    public int checkAllEnabled() {
        List<MonitoredService> services = serviceRepository.findByEnabledTrue();
        services.forEach(service -> checkNow(service, CheckSource.CRON));
        return services.size();
    }

    @Transactional(readOnly = true)
    public AvailabilityReport availability(Long serviceId, PeriodRange range) {
        MonitoredService service = getServiceOrThrow(serviceId);
        List<AvailabilityCheck> checks = loadChecks(serviceId, range);
        long up = checks.stream().filter(check -> check.getStatus() == CheckStatus.UP).count();
        return new AvailabilityReport(
                service.getId(),
                service.getName(),
                range.from(),
                range.to(),
                checks.size(),
                up,
                checks.size() - up,
                AvailabilityCalculator.availabilityPercent(up, checks.size()),
                AvailabilityCalculator.downtimePeriods(checks),
                AvailabilityCalculator.errorCounts(checks)
        );
    }

    @Transactional(readOnly = true)
    public List<DowntimePeriod> downtime(Long serviceId, PeriodRange range) {
        getServiceOrThrow(serviceId);
        return AvailabilityCalculator.downtimePeriods(loadChecks(serviceId, range));
    }

    @Transactional(readOnly = true)
    public Page<CheckResponse> checks(Long serviceId, PeriodRange range, Pageable pageable) {
        getServiceOrThrow(serviceId);
        return checkRepository
                .findByService_IdAndCheckedAtBetweenOrderByCheckedAtDesc(serviceId, range.from(), range.to(), pageable)
                .map(CheckResponse::from);
    }

    @Transactional(readOnly = true)
    public OverallStatistics overview(PeriodRange range) {
        List<ServiceAvailability> services = new ArrayList<>();
        Map<String, Long> totalErrors = new LinkedHashMap<>();
        for (MonitoredService service : serviceRepository.findAllByOrderByNameAsc()) {
            List<AvailabilityCheck> checks = loadChecks(service.getId(), range);
            ServiceAvailability availability = ServiceAvailability.of(service, checks);
            services.add(availability);
            availability.errorCounts().forEach((type, count) -> totalErrors.merge(type, count, Long::sum));
        }
        return new OverallStatistics(range.from(), range.to(), services, totalErrors);
    }

    private List<AvailabilityCheck> loadChecks(Long serviceId, PeriodRange range) {
        return checkRepository.findByService_IdAndCheckedAtBetweenOrderByCheckedAtAsc(serviceId, range.from(), range.to());
    }

    private MonitoredService getServiceOrThrow(Long serviceId) {
        return serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Сервис с id " + serviceId + " не найден"));
    }
}
