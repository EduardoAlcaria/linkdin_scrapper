package com.eduardo.linkedinscraper;

/** A job with its LLM-computed rank score. */
public record RankedJob(Job job, int score, String reason, String verdict) {
}
