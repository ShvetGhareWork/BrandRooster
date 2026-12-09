package com.rooster.repository;

import com.rooster.domain.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByEmployeeId(Long employeeId);
    List<Assignment> findByProcessId(Long processId);
    Optional<Assignment> findByEmployeeIdAndProcessId(Long employeeId, Long processId);
}
