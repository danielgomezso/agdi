package com.agdi;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
class Account extends GeneratedEntity {
    UUID authSubject;

    @ManyToOne(optional = false)
    @JoinColumn(name = "role_id")
    RoleEntry role;

    Long branchId;

    @ManyToMany
    @JoinTable(name = "staff_branches", joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "branch_id"))
    Set<Branch> staffBranches = new HashSet<>();

    List<Long> staffBranchIds() {
        return staffBranches.stream().map(Branch::getId).sorted().toList();
    }

    String firstName;

    String lastName;

    String email;

    String passwordHash;

    @Column(name = "is_enabled")
    @Convert(converter = SmallIntBooleanConverter.class)
    boolean enabled;
}
