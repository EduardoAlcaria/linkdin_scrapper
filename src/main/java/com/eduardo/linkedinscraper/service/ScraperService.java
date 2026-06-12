package com.eduardo.linkedinscraper.service;

import com.eduardo.linkedinscraper.infrastructure.cache.SeenCache;
import com.eduardo.linkedinscraper.infrastructure.linkedin.JobFilter;
import com.eduardo.linkedinscraper.infrastructure.linkedin.JobSource;
import com.eduardo.linkedinscraper.model.CvProfile;
import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.JobCard;
import com.eduardo.linkedinscraper.model.JobDetail;
import com.eduardo.linkedinscraper.repository.JobRepository;

import java.time.Instant;
import java.util.List;

public final class ScraperService {

    private static final int PAGE_SIZE = 25;

    private final JobSource jobSource;
    private final SeenCache seenCache;
    private final JobRepository jobRepository;
    private final CvProfile profile;
    private final String location;
    private final int maxPages;
    private final long delayMs;

    public ScraperService(JobSource jobSource, SeenCache seenCache,
                          JobRepository jobRepository, CvProfile profile,
                          String location, int maxPages, long delayMs) {
        this.jobSource = jobSource;
        this.seenCache = seenCache;
        this.jobRepository = jobRepository;
        this.profile = profile;
        this.location = location;
        this.maxPages = maxPages;
        this.delayMs = delayMs;
    }

    public int scrape() {
        int stored = 0;
        for (String keyword : profile.keywords()) {
            for (int page = 0; page < maxPages; page++) {
                int start = page * PAGE_SIZE;
                List<JobCard> cards = jobSource.search(keyword, location, start);
                if (cards.isEmpty()) {
                    break;
                }
                for (JobCard card : cards) {
                    if (!JobFilter.isJavaBackend(card.title())) {
                        continue;
                    }
                    if (seenCache.isSeen(card.id())) {
                        continue;
                    }
                    JobDetail detail = jobSource.detail(card.id());
                    if (!JobFilter.isJavaBackend(card.title(), detail.description())) {
                        seenCache.markSeen(card.id());
                        continue;
                    }
                    jobRepository.upsert(new Job(
                            card.id(), card.title(), card.company(), card.location(),
                            card.url(), card.postedDate(), detail.seniority(),
                            detail.employmentType(), detail.description(),
                            keyword, Instant.now().toString()));
                    seenCache.markSeen(card.id());
                    stored++;
                    sleep(delayMs);
                }
            }
        }
        return stored;
    }

    private static void sleep(long ms) {
        if (ms <= 0) {
            return;
        }
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
