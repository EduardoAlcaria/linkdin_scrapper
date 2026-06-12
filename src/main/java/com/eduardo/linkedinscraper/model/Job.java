package com.eduardo.linkedinscraper.model;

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
