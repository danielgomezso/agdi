package com.agdi.repository;

import java.util.Optional;
import com.agdi.model.entity.RoleEntry;
import com.agdi.model.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleEntryRepository extends JpaRepository<RoleEntry, Long> {
    Optional<RoleEntry> findByCode(Role code);
}
