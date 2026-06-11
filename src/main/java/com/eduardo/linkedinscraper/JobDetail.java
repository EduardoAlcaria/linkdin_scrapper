package com.eduardo.linkedinscraper;

/** Full job detail fetched from a job posting page. */
public record JobDetail(
        String description,
        String seniority,
        String employmentType) {
}
