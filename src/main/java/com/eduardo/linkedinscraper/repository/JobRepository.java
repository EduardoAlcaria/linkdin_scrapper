package com.eduardo.linkedinscraper.repository;

import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.RankResult;
import com.eduardo.linkedinscraper.model.RankedJob;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class JobRepository implements AutoCloseable {

    private static final String SCHEMA_JOBS = """
            CREATE TABLE IF NOT EXISTS jobs (
                id TEXT PRIMARY KEY,
                title TEXT,
                company TEXT,
                location TEXT,
                url TEXT,
                posted_date TEXT,
                seniority TEXT,
                employment_type TEXT,
                description TEXT,
                keyword_hit TEXT,
                scraped_at TEXT
            )
            """;

    private static final String SCHEMA_RANKINGS = """
            CREATE TABLE IF NOT EXISTS job_rankings (
                job_id TEXT PRIMARY KEY REFERENCES jobs(id),
                score INTEGER NOT NULL,
                reason TEXT,
                verdict TEXT,
                ranked_at TEXT
            )
            """;

    private static final String UPSERT_JOB = """
            INSERT INTO jobs (id, title, company, location, url, posted_date,
                              seniority, employment_type, description, keyword_hit, scraped_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                title=excluded.title,
                company=excluded.company,
                location=excluded.location,
                url=excluded.url,
                posted_date=excluded.posted_date,
                seniority=excluded.seniority,
                employment_type=excluded.employment_type,
                description=excluded.description,
                keyword_hit=excluded.keyword_hit,
                scraped_at=excluded.scraped_at
            """;

    private static final String UPSERT_RANKING = """
            INSERT INTO job_rankings (job_id, score, reason, verdict, ranked_at)
            VALUES (?, ?, ?, ?, datetime('now'))
            ON CONFLICT(job_id) DO UPDATE SET
                score=excluded.score,
                reason=excluded.reason,
                verdict=excluded.verdict,
                ranked_at=excluded.ranked_at
            """;

    private static final String SELECT_RANKED = """
            SELECT j.*, r.score, r.reason, r.verdict
            FROM jobs j
            JOIN job_rankings r ON j.id = r.job_id
            ORDER BY r.score DESC
            """;

    private final Connection conn;

    public JobRepository(String jdbcUrl) {
        try {
            this.conn = DriverManager.getConnection(jdbcUrl);
            exec(SCHEMA_JOBS);
            exec(SCHEMA_RANKINGS);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to open job repository: " + jdbcUrl, e);
        }
    }

    public void upsert(Job job) {
        try (PreparedStatement ps = conn.prepareStatement(UPSERT_JOB)) {
            ps.setString(1, job.id());
            ps.setString(2, job.title());
            ps.setString(3, job.company());
            ps.setString(4, job.location());
            ps.setString(5, job.url());
            ps.setString(6, job.postedDate());
            ps.setString(7, job.seniority());
            ps.setString(8, job.employmentType());
            ps.setString(9, job.description());
            ps.setString(10, job.keywordHit());
            ps.setString(11, job.scrapedAt());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to upsert job " + job.id(), e);
        }
    }

    public void saveRanking(String jobId, RankResult result) {
        try (PreparedStatement ps = conn.prepareStatement(UPSERT_RANKING)) {
            ps.setString(1, jobId);
            ps.setInt(2, result.score());
            ps.setString(3, result.reason());
            ps.setString(4, result.verdict());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save ranking for job " + jobId, e);
        }
    }

    public Optional<Job> findById(String id) {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM jobs WHERE id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapJob(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find job " + id, e);
        }
        return Optional.empty();
    }

    public List<Job> allJobs() {
        List<Job> out = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM jobs");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(mapJob(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to read jobs", e);
        }
        return out;
    }

    public List<RankedJob> rankedJobs() {
        List<RankedJob> out = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_RANKED);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new RankedJob(mapJob(rs), rs.getInt("score"),
                        rs.getString("reason"), rs.getString("verdict")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to read ranked jobs", e);
        }
        return out;
    }

    public Set<String> rankedJobIds() {
        Set<String> ids = new HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT job_id FROM job_rankings");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getString("job_id"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to read ranked job ids", e);
        }
        return ids;
    }

    private static Job mapJob(ResultSet rs) throws SQLException {
        return new Job(
                rs.getString("id"),
                rs.getString("title"),
                rs.getString("company"),
                rs.getString("location"),
                rs.getString("url"),
                rs.getString("posted_date"),
                rs.getString("seniority"),
                rs.getString("employment_type"),
                rs.getString("description"),
                rs.getString("keyword_hit"),
                rs.getString("scraped_at"));
    }

    private void exec(String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.execute();
        }
    }

    @Override
    public void close() {
        try {
            conn.close();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to close job repository", e);
        }
    }
}
