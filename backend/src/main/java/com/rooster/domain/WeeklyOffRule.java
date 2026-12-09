package com.rooster.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "weekly_off_rule")
public class WeeklyOffRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false, unique = true)
    private Long employeeId;

    @Column(name = "offs_per_week", nullable = false)
    private int offsPerWeek = 1;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "preferred_days", columnDefinition = "text[]", nullable = false)
    private List<String> preferredDays = new ArrayList<>();

    @Column(name = "is_mandatory", nullable = false)
    private boolean isMandatory = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public int getOffsPerWeek() { return offsPerWeek; }
    public void setOffsPerWeek(int offsPerWeek) { this.offsPerWeek = offsPerWeek; }
    public List<String> getPreferredDays() { return preferredDays; }
    public void setPreferredDays(List<String> preferredDays) { this.preferredDays = preferredDays; }
    public boolean isMandatory() { return isMandatory; }
    public void setMandatory(boolean mandatory) { isMandatory = mandatory; }
}
