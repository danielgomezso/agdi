package com.agdi;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface LandingEntryRepository extends JpaRepository<LandingEntry, String> {
    List<LandingEntry> findAllByOrderByConfigKey();
}
