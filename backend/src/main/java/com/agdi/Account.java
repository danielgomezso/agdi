package com.agdi;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "users")
class Account extends GeneratedEntity {
    UUID authSubject;

    @ManyToOne(optional = false)
    @JoinColumn(name = "role_id")
    RoleEntry role;

    Long branchId;

    String firstName;

    String lastName;

    String email;

    String passwordHash;

    @Column(name = "is_enabled")
    @Convert(converter = SmallIntBooleanConverter.class)
    boolean enabled;
}
