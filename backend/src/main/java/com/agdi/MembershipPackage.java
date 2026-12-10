package com.agdi;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "membership_packages")
class MembershipPackage extends GeneratedEntity {
    String name;

    String description;

    int durationDays;

    BigDecimal price;

    @Column(columnDefinition = "CHAR(3)")
    String currencyCode;

    @Convert(converter = SmallIntBooleanConverter.class)
    boolean includesNutrition;

    @Column(name = "is_available")
    @Convert(converter = SmallIntBooleanConverter.class)
    boolean available;
}
