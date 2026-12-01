package com.ops.seo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface KeywordRankRepository extends JpaRepository<KeywordRank, Long> {
    Optional<KeywordRank> findByKeywordIdAndSearchEngineAndCheckedDate(Long keywordId, String searchEngine, LocalDate date);
    List<KeywordRank> findTop20ByKeywordIdOrderByCheckedDateDesc(Long keywordId);
}
