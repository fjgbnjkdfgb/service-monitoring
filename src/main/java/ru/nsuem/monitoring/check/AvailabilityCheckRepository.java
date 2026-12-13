package ru.nsuem.monitoring.check;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AvailabilityCheckRepository extends JpaRepository<AvailabilityCheck, Long> {

    List<AvailabilityCheck> findByService_IdAndCheckedAtBetweenOrderByCheckedAtAsc(Long serviceId, LocalDateTime from, LocalDateTime to);

    Page<AvailabilityCheck> findByService_IdAndCheckedAtBetweenOrderByCheckedAtDesc(Long serviceId, LocalDateTime from, LocalDateTime to, Pageable pageable);

    Optional<AvailabilityCheck> findTopByService_IdOrderByCheckedAtDesc(Long serviceId);

    @Modifying
    void deleteByService_Id(Long serviceId);
}
