package com.rooster.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "public_holiday")
public class PublicHoliday {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "applies_to_all", nullable = false)
    private boolean appliesToAll = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "holiday_brand", joinColumns = @JoinColumn(name = "holiday_id"))
    @Column(name = "brand_id")
    private Set<Long> brandIds = new HashSet<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isAppliesToAll() { return appliesToAll; }
    public void setAppliesToAll(boolean appliesToAll) { this.appliesToAll = appliesToAll; }
    public Set<Long> getBrandIds() { return brandIds; }
    public void setBrandIds(Set<Long> brandIds) { this.brandIds = brandIds; }
}
