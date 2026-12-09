package com.rooster.domain;

import com.rooster.engine.model.ConflictSeverity;
import com.rooster.engine.model.ConflictType;
import com.rooster.engine.model.SuggestedFix;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "conflict")
public class ConflictEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "roster_id", nullable = false)
    private Long rosterId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConflictSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private ConflictType type;

    @Column(name = "brand_id")
    private Long brandId;

    @Column(name = "process_id")
    private Long processId;

    @Column(name = "employee_id")
    private Long employeeId;

    private LocalDate date;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "suggested_fix_json", columnDefinition = "jsonb", nullable = false)
    private List<SuggestedFix> suggestedFixJson = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRosterId() { return rosterId; }
    public void setRosterId(Long rosterId) { this.rosterId = rosterId; }
    public ConflictSeverity getSeverity() { return severity; }
    public void setSeverity(ConflictSeverity severity) { this.severity = severity; }
    public ConflictType getType() { return type; }
    public void setType(ConflictType type) { this.type = type; }
    public Long getBrandId() { return brandId; }
    public void setBrandId(Long brandId) { this.brandId = brandId; }
    public Long getProcessId() { return processId; }
    public void setProcessId(Long processId) { this.processId = processId; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<SuggestedFix> getSuggestedFixJson() { return suggestedFixJson; }
    public void setSuggestedFixJson(List<SuggestedFix> suggestedFixJson) { this.suggestedFixJson = suggestedFixJson; }
}
