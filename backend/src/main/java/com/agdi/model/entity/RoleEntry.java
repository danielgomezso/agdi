package com.agdi.model.entity;

import com.agdi.model.enums.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles")
public class RoleEntry {
    @Id
    public Long id;

    @Enumerated(EnumType.STRING)
    public Role code;
}
