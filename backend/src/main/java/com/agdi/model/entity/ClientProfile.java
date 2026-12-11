package com.agdi.model.entity;

import java.time.LocalDate;
import com.agdi.model.enums.MembershipStatus;
import com.agdi.model.enums.OverdueOverride;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "client_profiles")
public class ClientProfile {
    @Id
    public Long userId;

    public LocalDate birthDate;

    public LocalDate joinedOn;

    @Enumerated(EnumType.STRING)
    public MembershipStatus membershipStatus;

    public Long packageId;

    @Enumerated(EnumType.STRING)
    public OverdueOverride overdueOverride;

    public Boolean nutritionEnabled;
}
