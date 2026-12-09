package com.rooster.domain;

import com.rooster.engine.model.CalendarType;
import jakarta.persistence.*;

@Entity
@Table(name = "process")
public class ProcessEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "brand_id", nullable = false)
    private Long brandId;

    @Column(nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "calendar_type", length = 40)
    private CalendarType calendarType;

    @Column(name = "default_min_staff", nullable = false)
    private int defaultMinStaff = 1;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBrandId() { return brandId; }
    public void setBrandId(Long brandId) { this.brandId = brandId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public CalendarType getCalendarType() { return calendarType; }
    public void setCalendarType(CalendarType calendarType) { this.calendarType = calendarType; }
    public int getDefaultMinStaff() { return defaultMinStaff; }
    public void setDefaultMinStaff(int defaultMinStaff) { this.defaultMinStaff = defaultMinStaff; }
}
