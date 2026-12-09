package com.rooster.repository;

import com.rooster.domain.ConflictEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConflictRepository extends JpaRepository<ConflictEntity, Long> {
    List<ConflictEntity> findByRosterIdOrderBySeverityAscDateAsc(Long rosterId);
    void deleteByRosterId(Long rosterId);
}
