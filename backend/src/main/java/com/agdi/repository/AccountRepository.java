package com.agdi.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.agdi.model.entity.Account;
import com.agdi.model.enums.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByEmailIgnoreCase(String email);
    @EntityGraph(attributePaths = {"role", "staffBranches"})
    Optional<Account> findByAuthSubject(UUID authSubject);
    boolean existsByEmailIgnoreCase(String email);
    List<Account> findByBranchIdInAndRole_CodeOrderById(Collection<Long> branchIds, Role role);
    List<Account> findByRole_CodeInOrderById(Collection<Role> roles);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from Account account where account.id = :id")
    Optional<Account> lockById(@Param("id") Long id);
}
