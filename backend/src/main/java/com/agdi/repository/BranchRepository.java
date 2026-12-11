package com.agdi.repository;

import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.Branch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    List<Branch> findAllByOrderByName();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select branch from Branch branch where branch.id = :id")
    Optional<Branch> lockById(@Param("id") Long id);
}
