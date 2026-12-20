package ru.nsuem.monitoring.check;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import ru.nsuem.monitoring.service.MonitoredService;

import java.time.LocalDateTime;

@Entity
@Table(name = "availability_checks", indexes = @Index(name = "idx_checks_service_time", columnList = "service_id, checked_at"))
public class AvailabilityCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private MonitoredService service;

    @Column(name = "checked_at", nullable = false)
    private LocalDateTime checkedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CheckStatus status;

    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(name = "response_time_ms", nullable = false)
    private long responseTimeMs;

    @Enumerated(EnumType.STRING)
    @Column(name = "error_type", length = 30)
    private ErrorType errorType;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "check_source", nullable = false, length = 10)
    private CheckSource checkSource = CheckSource.CRON;

    @Column(name = "error_reason", length = 255)
    private String errorReason;

    protected AvailabilityCheck() {
    }

    public AvailabilityCheck(MonitoredService service, LocalDateTime checkedAt, CheckStatus status,
                             Integer httpStatus, long responseTimeMs, ErrorType errorType, String errorMessage,
                             CheckSource checkSource, String errorReason) {
        this.service = service;
        this.checkedAt = checkedAt;
        this.status = status;
        this.httpStatus = httpStatus;
        this.responseTimeMs = responseTimeMs;
        this.errorType = errorType;
        this.errorMessage = errorMessage;
        this.checkSource = checkSource == null ? CheckSource.CRON : checkSource;
        this.errorReason = errorReason;
    }

    public AvailabilityCheck(MonitoredService service, LocalDateTime checkedAt, CheckStatus status,
                             Integer httpStatus, long responseTimeMs, ErrorType errorType, String errorMessage) {
        this(service, checkedAt, status, httpStatus, responseTimeMs, errorType, errorMessage,
                CheckSource.CRON, errorType == null ? null : errorType.title());
    }

    public Long getId() {
        return id;
    }

    public MonitoredService getService() {
        return service;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }

    public CheckStatus getStatus() {
        return status;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public long getResponseTimeMs() {
        return responseTimeMs;
    }

    public ErrorType getErrorType() {
        return errorType;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public CheckSource getCheckSource() {
        return checkSource;
    }

    public String getErrorReason() {
        return errorReason;
    }
}
