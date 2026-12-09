package com.rooster.domain;

import com.rooster.engine.model.EntrySource;
import com.rooster.engine.model.EntryStatus;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "roster_entry")
public class RosterEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "roster_id", nullable = false)
    private Long rosterId;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EntryStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EntrySource source;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRosterId() { return rosterId; }
    public void setRosterId(Long rosterId) { this.rosterId = rosterId; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public EntryStatus getStatus() { return status; }
    public void setStatus(EntryStatus status) { this.status = status; }
    public EntrySource getSource() { return source; }
    public void setSource(EntrySource source) { this.source = source; }
}
