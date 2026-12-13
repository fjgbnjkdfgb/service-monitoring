package ru.nsuem.monitoring.check;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScheduledHealthCheck {

    private static final Logger log = LoggerFactory.getLogger(ScheduledHealthCheck.class);

    private final MonitoringService monitoringService;

    public ScheduledHealthCheck(MonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @Scheduled(cron = "${monitoring.cron:0/30 * * * * *}")
    public void checkAllEnabledServices() {
        int checked = monitoringService.checkAllEnabled();
        if (checked > 0) {
            log.info("Периодическая проверка доступности: проверено сервисов — {}", checked);
        }
    }
}
