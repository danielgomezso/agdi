package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles")
class RoleEntry {
    @Id
    Long id;

    @Enumerated(EnumType.STRING)
    Role code;
}
