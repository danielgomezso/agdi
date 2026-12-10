package com.agdi;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface RoleEntryRepository extends JpaRepository<RoleEntry, Long> {
    Optional<RoleEntry> findByCode(Role code);
}
