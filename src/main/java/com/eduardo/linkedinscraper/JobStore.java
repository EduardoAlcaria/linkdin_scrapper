package com.eduardo.linkedinscraper;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** SQLite persistence for scraped jobs. Idempotent upsert keyed on job id. */
public final class JobStore implements AutoCloseable {

    private static final String SCHEMA = """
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

    private static final String UPSERT = """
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

    private final Connection conn;

    public JobStore(String jdbcUrl) {
        try {
            this.conn = DriverManager.getConnection(jdbcUrl);
            try (PreparedStatement ps = conn.prepareStatement(SCHEMA)) {
                ps.execute();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to open job store: " + jdbcUrl, e);
        }
    }

    public void upsert(Job job) {
        try (PreparedStatement ps = conn.prepareStatement(UPSERT)) {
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

    public List<Job> allJobs() {
        List<Job> out = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM jobs");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Job(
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
                        rs.getString("scraped_at")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to read jobs", e);
        }
        return out;
    }

    @Override
    public void close() {
        try {
            conn.close();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to close job store", e);
        }
    }
}
