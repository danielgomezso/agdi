package com.agdi.repository;

import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.ChangeRequest;
import com.agdi.model.enums.RequestType;
import com.agdi.model.enums.ReviewStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChangeRequestRepository extends JpaRepository<ChangeRequest, Long> {
    List<ChangeRequest> findByClientIdOrderByIdDesc(Long clientId);
    List<ChangeRequest> findAllByOrderByIdDesc();
    List<ChangeRequest> findByStatusOrderByIdDesc(ReviewStatus status);
    boolean existsByClientIdAndRequestTypeAndStatus(Long clientId, RequestType type, ReviewStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select change from ChangeRequest change where change.id = :id")
    Optional<ChangeRequest> lockById(@Param("id") Long id);
}
