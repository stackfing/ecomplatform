package com.ops.modelhub;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    Optional<Evaluation> findFirstByVariantIdAndEvaluatorTypeOrderByIdDesc(Long variantId, Evaluation.EvaluatorType type);
    List<Evaluation> findByVariantIdInAndEvaluatorType(Collection<Long> variantIds, Evaluation.EvaluatorType type);
    List<Evaluation> findByVariantIdOrderByIdDesc(Long variantId);
}
