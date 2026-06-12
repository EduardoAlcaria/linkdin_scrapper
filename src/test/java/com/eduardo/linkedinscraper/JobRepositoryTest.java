package com.eduardo.linkedinscraper;

import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.repository.JobRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JobRepositoryTest {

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
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            repo.upsert(makeJob("123"));
            List<Job> rows = repo.allJobs();
            assertEquals(1, rows.size());
            assertEquals("ACT Digital", rows.get(0).company());
        }
    }

    @Test
    void upsertIsIdempotentOnId() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            repo.upsert(makeJob("9"));
            Job updated = new Job("9", "Senior Java Engineer", "ACT Digital",
                    "Porto Alegre", "url", "2026-06-01", "Senior", "Full-time",
                    "desc", "Java Backend", "2026-06-11T10:00:00Z");
            repo.upsert(updated);
            List<Job> rows = repo.allJobs();
            assertEquals(1, rows.size());
            assertEquals("Senior Java Engineer", rows.get(0).title());
        }
    }

    @Test
    void findByIdReturnsJob() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            repo.upsert(makeJob("42"));
            Optional<Job> found = repo.findById("42");
            assertTrue(found.isPresent());
            assertEquals("ACT Digital", found.get().company());
        }
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        try (JobRepository repo = new JobRepository("jdbc:sqlite::memory:")) {
            Optional<Job> found = repo.findById("nope");
            assertTrue(found.isEmpty());
        }
    }
}
