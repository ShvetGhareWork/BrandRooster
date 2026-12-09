package com.rooster.repository;

import com.rooster.domain.WeeklyOffRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface WeeklyOffRuleRepository extends JpaRepository<WeeklyOffRule, Long> {
    Optional<WeeklyOffRule> findByEmployeeId(Long employeeId);
}
