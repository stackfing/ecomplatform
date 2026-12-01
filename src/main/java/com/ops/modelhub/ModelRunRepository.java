package com.ops.modelhub;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ModelRunRepository extends JpaRepository<ModelRun, Long> {
    Optional<ModelRun> findByJobId(Long jobId);
    long countDistinctByContentItemIdAndGenerationRound(Long contentItemId, int generationRound);
    List<ModelRun> findByContentItemIdOrderByIdDesc(Long contentItemId);

    @Query(value = "SELECT m.model_name AS modelName, COUNT(*) AS runCount, AVG(e.total_score) AS averageScore, " +
            "AVG(m.cost) AS averageCost, AVG(m.duration_ms) AS averageDurationMs, " +
            "SUM(CASE WHEN c.selected_variant_id = m.variant_id THEN 1 ELSE 0 END) * 100.0 / COUNT(*) AS winRate " +
            "FROM model_run m JOIN evaluation e ON e.variant_id = m.variant_id AND e.evaluator_type = 'AUTOMATIC' " +
            "LEFT JOIN content_item c ON c.id = m.content_item_id GROUP BY m.model_name ORDER BY averageScore DESC", nativeQuery = true)
    List<ModelScoreProjection> scorecard();
}
