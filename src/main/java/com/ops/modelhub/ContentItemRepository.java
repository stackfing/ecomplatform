package com.ops.modelhub;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ContentItemRepository extends JpaRepository<ContentItem, Long> {
    List<ContentItem> findTop100ByOrderByCreatedAtDesc();
    long countByStatus(ContentStatus status);
    long countByTypeIn(Collection<ContentType> types);
    long countByStatusIn(Collection<ContentStatus> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ContentItem c WHERE c.id = :id")
    Optional<ContentItem> findLockedById(@Param("id") Long id);
}
