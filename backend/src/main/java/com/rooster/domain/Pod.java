package com.rooster.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "pod")
public class Pod {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(name = "lead_employee_id")
    private Long leadEmployeeId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Long getLeadEmployeeId() { return leadEmployeeId; }
    public void setLeadEmployeeId(Long leadEmployeeId) { this.leadEmployeeId = leadEmployeeId; }
}
