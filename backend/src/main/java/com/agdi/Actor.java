package com.agdi;

import java.security.Principal;

record Actor(Long id, Role role, Long branchId) implements Principal {
    @Override
    public String getName() {
        return id.toString();
    }
}
