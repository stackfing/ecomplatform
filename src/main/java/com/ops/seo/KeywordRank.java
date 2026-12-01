package com.ops.seo;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "keyword_rank", uniqueConstraints = @UniqueConstraint(name = "uk_rank_keyword_engine_date", columnNames = {"keyword_id", "search_engine", "checked_date"}))
public class KeywordRank {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "keyword_id", nullable = false)
    private Long keywordId;
    @Column(name = "search_engine", nullable = false, length = 40)
    private String searchEngine;
    @Column(name = "checked_date", nullable = false)
    private LocalDate checkedDate;
    @Column(name = "rank_position")
    private Integer rankPosition;
    @Column(nullable = false)
    private boolean indexed;
    @Column(nullable = false)
    private long clicks;
    @Column(nullable = false)
    private long impressions;

    public Long getId() { return id; }
    public Long getKeywordId() { return keywordId; }
    public void setKeywordId(Long keywordId) { this.keywordId = keywordId; }
    public String getSearchEngine() { return searchEngine; }
    public void setSearchEngine(String searchEngine) { this.searchEngine = searchEngine; }
    public LocalDate getCheckedDate() { return checkedDate; }
    public void setCheckedDate(LocalDate checkedDate) { this.checkedDate = checkedDate; }
    public Integer getRankPosition() { return rankPosition; }
    public void setRankPosition(Integer rankPosition) { this.rankPosition = rankPosition; }
    public boolean isIndexed() { return indexed; }
    public void setIndexed(boolean indexed) { this.indexed = indexed; }
    public long getClicks() { return clicks; }
    public void setClicks(long clicks) { this.clicks = clicks; }
    public long getImpressions() { return impressions; }
    public void setImpressions(long impressions) { this.impressions = impressions; }
}
