package com.rooster.domain;

import com.rooster.engine.model.TimeOffStatus;
import com.rooster.engine.model.TimeOffType;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "time_off")
public class TimeOff {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TimeOffType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TimeOffStatus status;

    @Column(columnDefinition = "TEXT")
    private String reason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public TimeOffType getType() { return type; }
    public void setType(TimeOffType type) { this.type = type; }
    public TimeOffStatus getStatus() { return status; }
    public void setStatus(TimeOffStatus status) { this.status = status; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
