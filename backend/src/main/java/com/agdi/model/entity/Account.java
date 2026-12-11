package com.agdi.model.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class Account extends GeneratedEntity {
    public UUID authSubject;

    @ManyToOne(optional = false)
    @JoinColumn(name = "role_id")
    public RoleEntry role;

    public Long branchId;

    @ManyToMany
    @JoinTable(name = "staff_branches", joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "branch_id"))
    public Set<Branch> staffBranches = new HashSet<>();

    public List<Long> staffBranchIds() {
        return staffBranches.stream().map(Branch::getId).sorted().toList();
    }

    public String firstName;

    public String lastName;

    public String email;

    public String passwordHash;

    @Column(name = "is_enabled")
    @Convert(converter = SmallIntBooleanConverter.class)
    public boolean enabled;
}
