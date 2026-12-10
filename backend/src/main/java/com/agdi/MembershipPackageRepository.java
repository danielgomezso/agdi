package com.agdi;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface MembershipPackageRepository extends JpaRepository<MembershipPackage, Long> {
    List<MembershipPackage> findByAvailableTrueOrderByName();
}
