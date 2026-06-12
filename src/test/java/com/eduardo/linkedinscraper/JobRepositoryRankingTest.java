package com.eduardo.linkedinscraper;

import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.RankResult;
import com.eduardo.linkedinscraper.model.RankedJob;
import com.eduardo.linkedinscraper.repository.JobRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JobRepositoryRankingTest {

    private static Job makeJob(String id) {
        return new Job(id, "Java Backend Engineer", "ACT", "Brazil",
                "https://linkedin.com/jobs/view/" + id, "2026-06-01",
                "Mid", "Full-time", "Spring Boot Java 21", "Java Backend",
                "2026-06-11T00:00:00Z");
    }

    @Test
    void saveAndReadRanking() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            repo.upsert(makeJob("1"));
            repo.saveRanking("1", new RankResult(85, "Strong Spring Boot match", "strong_match"));

            List<RankedJob> ranked = repo.rankedJobs();
            assertEquals(1, ranked.size());
            assertEquals(85, ranked.get(0).score());
            assertEquals("strong_match", ranked.get(0).verdict());
            assertEquals("ACT", ranked.get(0).job().company());
        }
    }

    @Test
    void rankedJobsOrderedByScoreDesc() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            repo.upsert(makeJob("1"));
            repo.upsert(makeJob("2"));
            repo.upsert(makeJob("3"));
            repo.saveRanking("1", new RankResult(60, "ok", "good_match"));
            repo.saveRanking("2", new RankResult(90, "excellent", "strong_match"));
            repo.saveRanking("3", new RankResult(40, "weak", "weak_match"));

            List<RankedJob> ranked = repo.rankedJobs();
            assertEquals(3, ranked.size());
            assertEquals("2", ranked.get(0).job().id());
            assertEquals("1", ranked.get(1).job().id());
            assertEquals("3", ranked.get(2).job().id());
        }
    }

    @Test
    void saveRankingIsIdempotent() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            repo.upsert(makeJob("1"));
            repo.saveRanking("1", new RankResult(70, "first", "good_match"));
            repo.saveRanking("1", new RankResult(88, "updated", "strong_match"));

            List<RankedJob> ranked = repo.rankedJobs();
            assertEquals(1, ranked.size());
            assertEquals(88, ranked.get(0).score());
        }
    }
}
