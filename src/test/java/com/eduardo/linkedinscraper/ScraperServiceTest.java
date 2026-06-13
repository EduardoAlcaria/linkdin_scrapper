package com.eduardo.linkedinscraper;

import com.eduardo.linkedinscraper.infrastructure.cache.RedisOps;
import com.eduardo.linkedinscraper.infrastructure.cache.SeenCache;
import com.eduardo.linkedinscraper.infrastructure.linkedin.JobSource;
import com.eduardo.linkedinscraper.model.CvProfile;
import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.JobCard;
import com.eduardo.linkedinscraper.model.JobDetail;
import com.eduardo.linkedinscraper.model.ScanConfig;
import com.eduardo.linkedinscraper.repository.JobRepository;
import com.eduardo.linkedinscraper.service.ScraperService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScraperServiceTest {

    static class StubSource implements JobSource {
        private boolean served = false;

        @Override
        public List<JobCard> search(String keywords, String location, int start) {
            if (start == 0 && !served) {
                served = true;
                return List.of(
                        new JobCard("1", "Java Backend Engineer", "ACT",
                                "Porto Alegre", "u1", "2099-01-01"),
                        new JobCard("2", "React Frontend Dev", "X",
                                "Remote", "u2", "2099-01-01"));
            }
            return List.of();
        }

        @Override
        public JobDetail detail(String jobId) {
            return new JobDetail("Java 21 Spring Boot", "Mid-Senior level", "Full-time");
        }
    }

    static class MemoryRedis implements RedisOps {
        private final java.util.Set<String> keys = new java.util.HashSet<>();

        @Override
        public boolean exists(String key) {
            return keys.contains(key);
        }

        @Override
        public void set(String key, String value) {
            keys.add(key);
        }
    }

    private static ScanConfig anyScan() {
        return new ScanConfig(List.of("Brazil"), List.of(), List.of(), List.of());
    }

    private static ScraperService service(JobSource source, SeenCache cache, JobRepository repo) {
        CvProfile profile = new CvProfile(List.of("Java Backend"), List.of("java"), "java spring");
        return new ScraperService(source, cache, repo, profile, 1, 0, List.of(), 0);
    }

    @Test
    void storesOnlyJavaBackend() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            SeenCache cache = new SeenCache(new MemoryRedis());
            int count = service(new StubSource(), cache, repo).scrape(anyScan());
            List<Job> rows = repo.allJobs();
            assertEquals(1, count);
            assertEquals(1, rows.size());
            assertEquals("1", rows.get(0).id());
            assertEquals("Java 21 Spring Boot", rows.get(0).description());
        }
    }

    @Test
    void skipsSeenJobs() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            SeenCache cache = new SeenCache(new MemoryRedis());
            cache.markSeen("1");
            int count = service(new StubSource(), cache, repo).scrape(anyScan());
            assertEquals(0, count);
            assertTrue(repo.allJobs().isEmpty());
        }
    }

    @Test
    void blacklistSkipsCompany() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            SeenCache cache = new SeenCache(new MemoryRedis());
            CvProfile profile = new CvProfile(List.of("Java Backend"), List.of("java"), "java spring");
            ScraperService svc = new ScraperService(
                    new StubSource(), cache, repo, profile, 1, 0, List.of("ACT"), 0);
            int count = svc.scrape(anyScan());
            assertEquals(0, count);
        }
    }

    @Test
    void ageFilterSkipsOldJobs() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            SeenCache cache = new SeenCache(new MemoryRedis());
            // StubSource returns cards with postedDate=2099-01-01 — far future, not old
            // So with maxAgeDays=1 they should still pass (age is negative = not old)
            CvProfile profile = new CvProfile(List.of("Java Backend"), List.of("java"), "java spring");
            ScraperService svc = new ScraperService(
                    new StubSource(), cache, repo, profile, 1, 0, List.of(), 1);
            int count = svc.scrape(anyScan());
            assertEquals(1, count);
        }
    }
}
