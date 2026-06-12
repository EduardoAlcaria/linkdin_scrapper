package com.eduardo.linkedinscraper.model;

public record JobCard(
        String id,
        String title,
        String company,
        String location,
        String url,
        String postedDate) {
}
