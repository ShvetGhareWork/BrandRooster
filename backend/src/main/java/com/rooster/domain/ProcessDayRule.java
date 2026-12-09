package com.rooster.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "process_day_rule")
public class ProcessDayRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "process_id", nullable = false)
    private Long processId;

    @Column(length = 20)
    private String weekday;

    @Column(name = "specific_date")
    private LocalDate specificDate;

    @Column(name = "min_staff", nullable = false)
    private int minStaff;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProcessId() { return processId; }
    public void setProcessId(Long processId) { this.processId = processId; }
    public String getWeekday() { return weekday; }
    public void setWeekday(String weekday) { this.weekday = weekday; }
    public LocalDate getSpecificDate() { return specificDate; }
    public void setSpecificDate(LocalDate specificDate) { this.specificDate = specificDate; }
    public int getMinStaff() { return minStaff; }
    public void setMinStaff(int minStaff) { this.minStaff = minStaff; }
}
