package com.eduardo.linkedinscraper;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ScraperRankTest {


    private static Job job(String id, String title) {
        return new Job(id, title, "Co", "Brazil", "url", "2026-06-01",
                "Mid", "Full-time", "Spring Boot Java 21", "Java Backend",
                "2026-06-11T00:00:00Z");
    }

    @Test
    void rankJobsWritesResultsToStore() {
        try (JobStore store = new JobStore("jdbc:sqlite::memory:")) {
            store.upsert(job("1", "Java Backend Engineer"));
            store.upsert(job("2", "Java Developer"));

            Ranker ranker = mock(Ranker.class);
            when(ranker.rank(any(), any()))
                    .thenReturn(new RankResult(85, "good match", "strong_match"))
                    .thenReturn(new RankResult(70, "ok match", "good_match"));

            CvProfile profile = new CvProfile(
                    List.of("Java Backend"), List.of("java"), "java spring boot");

            int count = Scraper.runRank(profile, store, ranker);

            assertEquals(2, count);
            List<RankedJob> ranked = store.rankedJobs();
            assertEquals(2, ranked.size());
            assertEquals("1", ranked.get(0).job().id()); // score 85 first
            assertEquals(85, ranked.get(0).score());
        }
    }

    @Test
    void rankSkipsAlreadyRankedJobs() {
        try (JobStore store = new JobStore("jdbc:sqlite::memory:")) {
            store.upsert(job("1", "Java Backend Engineer"));
            store.saveRanking("1", new RankResult(80, "already ranked", "strong_match"));

            Ranker ranker = mock(Ranker.class);
            CvProfile profile = new CvProfile(
                    List.of("Java Backend"), List.of("java"), "java spring");

            int count = Scraper.runRank(profile, store, ranker);

            assertEquals(0, count);
            verify(ranker, never()).rank(any(), any());
        }
    }
}
