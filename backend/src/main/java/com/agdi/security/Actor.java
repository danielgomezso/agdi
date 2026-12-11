package com.agdi.security;

import java.security.Principal;
import java.util.List;
import com.agdi.model.enums.Role;

public record Actor(Long id, Role role, List<Long> branchIds) implements Principal {
    @Override
    public String getName() {
        return id.toString();
    }
}
