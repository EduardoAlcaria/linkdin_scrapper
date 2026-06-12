package com.eduardo.linkedinscraper;

/** Score returned by the local LLM for a single job posting. */
public record RankResult(int score, String reason, String verdict) {
}
