package com.eduardo.linkedinscraper;

/** A job as seen in search results, before fetching full detail. */
public record JobCard(
        String id,
        String title,
        String company,
        String location,
        String url,
        String postedDate) {
}
