package com.eduardo.linkedinscraper;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JobStoreTest {

    private static Job makeJob(String id) {
        return new Job(
                id,
                "Java Backend Engineer",
                "ACT Digital",
                "Porto Alegre, Brazil",
                "https://www.linkedin.com/jobs/view/" + id,
                "2026-06-01",
                "Mid-Senior",
                "Full-time",
                "Spring Boot, Java 21",
                "Java Backend",
                "2026-06-11T10:00:00Z");
    }

    @Test
    void upsertAndReadBack() {
        try (JobStore store = new JobStore("jdbc:sqlite::memory:")) {
            store.upsert(makeJob("123"));
            List<Job> rows = store.allJobs();
            assertEquals(1, rows.size());
            assertEquals("ACT Digital", rows.get(0).company());
        }
    }

    @Test
    void upsertIsIdempotentOnId() {
        try (JobStore store = new JobStore("jdbc:sqlite::memory:")) {
            store.upsert(makeJob("9"));
            Job updated = new Job("9", "Senior Java Engineer", "ACT Digital",
                    "Porto Alegre", "url", "2026-06-01", "Senior", "Full-time",
                    "desc", "Java Backend", "2026-06-11T10:00:00Z");
            store.upsert(updated);
            List<Job> rows = store.allJobs();
            assertEquals(1, rows.size());
            assertEquals("Senior Java Engineer", rows.get(0).title());
        }
    }
}
