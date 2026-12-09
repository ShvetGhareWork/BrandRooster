package com.rooster.repository;

import com.rooster.domain.RosterEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RosterEntryRepository extends JpaRepository<RosterEntry, Long> {
    List<RosterEntry> findByRosterIdOrderByEmployeeIdAscDateAsc(Long rosterId);
    Optional<RosterEntry> findByRosterIdAndEmployeeIdAndDate(Long rosterId, Long employeeId, LocalDate date);
    void deleteByRosterId(Long rosterId);
}
