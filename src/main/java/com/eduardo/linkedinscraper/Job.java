package com.eduardo.linkedinscraper;

/** A scraped LinkedIn job, fully detailed and ready to persist. */
public record Job(
        String id,
        String title,
        String company,
        String location,
        String url,
        String postedDate,
        String seniority,
        String employmentType,
        String description,
        String keywordHit,
        String scrapedAt) {
}
