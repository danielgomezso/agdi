package com.agdi.repository;

import java.util.List;
import com.agdi.model.entity.LandingEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LandingEntryRepository extends JpaRepository<LandingEntry, String> {
    List<LandingEntry> findAllByOrderByConfigKey();
}
