package com.eduardo.linkedinscraper;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScraperTest {

    /** Serves one page of cards on the first call, then nothing; canned detail. */
    static class StubSource implements JobSource {
        private boolean served = false;

        @Override
        public List<JobCard> search(String keywords, String location, int start) {
            if (start == 0 && !served) {
                served = true;
                return List.of(
                        new JobCard("1", "Java Backend Engineer", "ACT",
                                "Porto Alegre", "u1", "2026-06-01"),
                        new JobCard("2", "React Frontend Dev", "X",
                                "Remote", "u2", "2026-06-02"));
            }
            return List.of();
        }

        @Override
        public JobDetail detail(String jobId) {
            return new JobDetail("Java 21 Spring Boot", "Mid", "Full-time");
        }
    }

    /** In-memory RedisOps stand-in. */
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

    @Test
    void storesOnlyJavaBackend() {
        try (JobStore store = new JobStore("jdbc:sqlite::memory:")) {
            SeenCache cache = new SeenCache(new MemoryRedis());
            int count = Scraper.runScrape(
                    List.of("Java Backend"), "Brazil",
                    new StubSource(), cache, store, 1, 0);
            List<Job> rows = store.allJobs();
            assertEquals(1, count);
            assertEquals(1, rows.size());
            assertEquals("1", rows.get(0).id());
            assertEquals("Java 21 Spring Boot", rows.get(0).description());
        }
    }

    @Test
    void skipsSeenJobs() {
        try (JobStore store = new JobStore("jdbc:sqlite::memory:")) {
            SeenCache cache = new SeenCache(new MemoryRedis());
            cache.markSeen("1");
            int count = Scraper.runScrape(
                    List.of("Java Backend"), "Brazil",
                    new StubSource(), cache, store, 1, 0);
            assertEquals(0, count);
            assertTrue(store.allJobs().isEmpty());
        }
    }
}
