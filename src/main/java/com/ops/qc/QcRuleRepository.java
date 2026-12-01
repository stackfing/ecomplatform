package com.ops.qc;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QcRuleRepository extends JpaRepository<QcRule, Long> {
    List<QcRule> findByEnabledTrue();
}
