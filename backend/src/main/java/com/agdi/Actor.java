package com.agdi;

import java.security.Principal;
import java.util.List;

record Actor(Long id, Role role, List<Long> branchIds) implements Principal {
    @Override
    public String getName() {
        return id.toString();
    }
}
