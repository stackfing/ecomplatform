package com.ops.modelhub;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ContentVariantRepository extends JpaRepository<ContentVariant, Long> {
    List<ContentVariant> findByContentItemIdOrderByIdDesc(Long contentItemId);
    List<ContentVariant> findByContentItemIdAndGenerationRound(Long contentItemId, int generationRound);
    @Query(value = "SELECT v.body FROM content_variant v JOIN content_item c ON c.id = v.content_item_id " +
            "WHERE c.status = 'PUBLISHED' ORDER BY v.id DESC LIMIT 50", nativeQuery = true)
    List<String> findRecentlyPublishedBodies();
}
