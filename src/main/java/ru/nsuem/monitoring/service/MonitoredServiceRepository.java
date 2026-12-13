package ru.nsuem.monitoring.service;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MonitoredServiceRepository extends JpaRepository<MonitoredService, Long> {

    Optional<MonitoredService> findByName(String name);

    List<MonitoredService> findAllByOrderByNameAsc();

    List<MonitoredService> findByEnabledTrue();
}
