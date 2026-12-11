package com.agdi;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ClientProfileRepository extends JpaRepository<ClientProfile, Long> {
    boolean existsByUserIdAndOverdueOverride(Long userId, OverdueOverride override);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select client from ClientProfile client where client.userId = :id")
    Optional<ClientProfile> lockById(@Param("id") Long id);

    @Query("select client.userId from ClientProfile client where client.membershipStatus <> :status")
    List<Long> findIdsByMembershipStatusNot(@Param("status") MembershipStatus status);
}
