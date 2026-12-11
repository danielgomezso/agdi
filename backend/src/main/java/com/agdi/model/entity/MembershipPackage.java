package com.agdi.model.entity;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "membership_packages")
public class MembershipPackage extends GeneratedEntity {
    public String name;

    public String description;

    public int durationDays;

    public BigDecimal price;

    @Column(columnDefinition = "CHAR(3)")
    public String currencyCode;

    @Convert(converter = SmallIntBooleanConverter.class)
    public boolean includesNutrition;

    @Column(name = "is_available")
    @Convert(converter = SmallIntBooleanConverter.class)
    public boolean available;
}
