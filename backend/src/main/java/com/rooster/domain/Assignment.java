package com.rooster.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "assignment")
public class Assignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "process_id", nullable = false)
    private Long processId;

    @Column(name = "is_backup", nullable = false)
    private boolean isBackup = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public Long getProcessId() { return processId; }
    public void setProcessId(Long processId) { this.processId = processId; }
    public boolean isBackup() { return isBackup; }
    public void setBackup(boolean backup) { isBackup = backup; }
}
