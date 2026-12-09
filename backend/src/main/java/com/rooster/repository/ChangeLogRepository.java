package com.rooster.repository;

import com.rooster.domain.ChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChangeLogRepository extends JpaRepository<ChangeLog, Long> {
    List<ChangeLog> findByRosterIdOrderByCreatedAtDesc(Long rosterId);
}
