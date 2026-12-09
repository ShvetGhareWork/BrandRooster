package com.rooster.repository;

import com.rooster.domain.TimeOff;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TimeOffRepository extends JpaRepository<TimeOff, Long> {
    List<TimeOff> findByEmployeeIdOrderByStartDateAsc(Long employeeId);
    List<TimeOff> findAllByOrderByStartDateAsc();
}
