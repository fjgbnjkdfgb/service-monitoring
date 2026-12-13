package ru.nsuem.monitoring.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.nsuem.monitoring.check.AvailabilityCheckRepository;
import ru.nsuem.monitoring.common.ConflictException;
import ru.nsuem.monitoring.common.ResourceNotFoundException;

import java.net.URI;
import java.util.List;

@Service
public class MonitoredServiceService {

    private final MonitoredServiceRepository serviceRepository;
    private final AvailabilityCheckRepository checkRepository;

    public MonitoredServiceService(MonitoredServiceRepository serviceRepository, AvailabilityCheckRepository checkRepository) {
        this.serviceRepository = serviceRepository;
        this.checkRepository = checkRepository;
    }

    @Transactional
    public ServiceResponse create(ServiceRequest request) {
        validateUrl(request.url());
        ensureNameFree(request.name(), null);
        boolean enabled = request.enabled() == null || request.enabled();
        MonitoredService service = serviceRepository.save(new MonitoredService(
                request.name().trim(), request.url().trim(), trimNullable(request.description()), enabled));
        return ServiceResponse.from(service, null);
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> list() {
        return serviceRepository.findAllByOrderByNameAsc().stream()
                .map(service -> ServiceResponse.from(service, checkRepository.findTopByService_IdOrderByCheckedAtDesc(service.getId()).orElse(null)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ServiceResponse getById(Long id) {
        MonitoredService service = getOrThrow(id);
        return ServiceResponse.from(service, checkRepository.findTopByService_IdOrderByCheckedAtDesc(id).orElse(null));
    }

    @Transactional(readOnly = true)
    public MonitoredService getOrThrow(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Сервис с id " + id + " не найден"));
    }

    @Transactional
    public ServiceResponse update(Long id, ServiceRequest request) {
        validateUrl(request.url());
        MonitoredService service = getOrThrow(id);
        ensureNameFree(request.name(), id);
        service.setName(request.name().trim());
        service.setUrl(request.url().trim());
        service.setDescription(trimNullable(request.description()));
        if (request.enabled() != null) {
            service.setEnabled(request.enabled());
        }
        return ServiceResponse.from(service, checkRepository.findTopByService_IdOrderByCheckedAtDesc(id).orElse(null));
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        checkRepository.deleteByService_Id(id);
        serviceRepository.deleteById(id);
    }

    private void ensureNameFree(String name, Long excludeId) {
        serviceRepository.findByName(name.trim()).ifPresent(existing -> {
            if (excludeId == null || !existing.getId().equals(excludeId)) {
                throw new ConflictException("Сервис с именем \"" + name.trim() + "\" уже существует");
            }
        });
    }

    private void validateUrl(String url) {
        try {
            URI uri = URI.create(url.trim());
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")) || uri.getHost() == null) {
                throw new IllegalArgumentException("URL сервиса должен начинаться с http:// или https:// и содержать адрес узла");
            }
        } catch (IllegalArgumentException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("URL сервиса")) {
                throw e;
            }
            throw new IllegalArgumentException("Некорректный URL сервиса: " + url);
        }
    }

    private String trimNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
