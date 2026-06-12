package com.eduardo.linkedinscraper.model;

public record RankedJob(Job job, int score, String reason, String verdict) {
}
