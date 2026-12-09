package com.rooster.repository;

import com.rooster.domain.ProcessDayRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProcessDayRuleRepository extends JpaRepository<ProcessDayRule, Long> {
    List<ProcessDayRule> findByProcessId(Long processId);
}
