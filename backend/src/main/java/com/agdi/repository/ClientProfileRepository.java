package com.agdi.repository;

import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.ClientProfile;
import com.agdi.model.enums.MembershipStatus;
import com.agdi.model.enums.OverdueOverride;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClientProfileRepository extends JpaRepository<ClientProfile, Long> {
    boolean existsByUserIdAndOverdueOverride(Long userId, OverdueOverride override);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select client from ClientProfile client where client.userId = :id")
    Optional<ClientProfile> lockById(@Param("id") Long id);

    @Query("select client.userId from ClientProfile client where client.membershipStatus <> :status")
    List<Long> findIdsByMembershipStatusNot(@Param("status") MembershipStatus status);
}
