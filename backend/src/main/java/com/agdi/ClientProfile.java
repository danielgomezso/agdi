package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "client_profiles")
class ClientProfile {
    @Id
    Long userId;

    LocalDate birthDate;

    LocalDate joinedOn;

    @Enumerated(EnumType.STRING)
    MembershipStatus membershipStatus;

    Long packageId;

    @Enumerated(EnumType.STRING)
    OverdueOverride overdueOverride;

    Boolean nutritionEnabled;
}
