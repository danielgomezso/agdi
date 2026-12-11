package com.agdi.repository;

import java.util.List;
import com.agdi.model.entity.MembershipPackage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MembershipPackageRepository extends JpaRepository<MembershipPackage, Long> {
    List<MembershipPackage> findByAvailableTrueOrderByName();
}
