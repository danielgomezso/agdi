package com.agdi.repository;

import java.util.Optional;
import com.agdi.model.entity.FeatureFlag;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FeatureFlagRepository extends JpaRepository<FeatureFlag, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select flag from FeatureFlag flag where flag.flagKey = :key")
    Optional<FeatureFlag> lockByKey(@Param("key") String key);
}
