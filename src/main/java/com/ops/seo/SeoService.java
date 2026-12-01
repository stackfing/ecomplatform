package com.ops.seo;

import com.ops.modelhub.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class SeoService {
    private final SeoKeywordRepository keywordRepository;
    private final KeywordRankRepository rankRepository;
    private final ModelhubService modelhubService;

    public SeoService(SeoKeywordRepository keywordRepository, KeywordRankRepository rankRepository, ModelhubService modelhubService) {
        this.keywordRepository = keywordRepository;
        this.rankRepository = rankRepository;
        this.modelhubService = modelhubService;
    }

    @Transactional
    public SeoKeyword create(String phrase, String targetPage, String searchEngine) {
        if (phrase == null || phrase.isBlank()) throw new IllegalArgumentException("Keyword is required");
        SeoKeyword keyword = new SeoKeyword();
        keyword.setPhrase(phrase.trim());
        keyword.setTargetPage(targetPage);
        keyword.setSearchEngine(searchEngine == null || searchEngine.isBlank() ? "google" : searchEngine.trim());
        keyword.setLanguage("en");
        return keywordRepository.save(keyword);
    }

    public ContentItem generate(Long keywordId, List<String> models) {
        SeoKeyword keyword = get(keywordId);
        return modelhubService.create(new CreateContentRequest(keyword.getPhrase(), ContentType.BLOG,
                keyword.getPhrase(), keyword.getTargetPage(), null, null, models));
    }

    @Transactional
    public KeywordRank recordRank(Long keywordId, LocalDate date, String engine, Integer position,
                                  boolean indexed, long clicks, long impressions) {
        SeoKeyword keyword = get(keywordId);
        LocalDate checkedDate = date == null ? LocalDate.now() : date;
        String searchEngine = engine == null || engine.isBlank() ? keyword.getSearchEngine() : engine;
        KeywordRank rank = rankRepository.findByKeywordIdAndSearchEngineAndCheckedDate(keywordId, searchEngine, checkedDate)
                .orElseGet(KeywordRank::new);
        rank.setKeywordId(keywordId);
        rank.setSearchEngine(searchEngine);
        rank.setCheckedDate(checkedDate);
        rank.setRankPosition(position);
        rank.setIndexed(indexed);
        rank.setClicks(clicks);
        rank.setImpressions(impressions);
        return rankRepository.save(rank);
    }

    public SeoKeyword get(Long id) { return keywordRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Keyword not found: " + id)); }
    public List<SeoKeyword> all() { return keywordRepository.findAll(); }
    public List<KeywordRank> ranks(Long keywordId) { return rankRepository.findTop20ByKeywordIdOrderByCheckedDateDesc(keywordId); }
    public long count() { return keywordRepository.count(); }
}
