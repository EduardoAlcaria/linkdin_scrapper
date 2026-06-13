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
    private final List<String> locations;
    private final List<String> targetCompanies;
    private final int maxPages;
    private final long delayMs;

    public ScraperService(JobSource jobSource, SeenCache seenCache,
                          JobRepository jobRepository, CvProfile profile,
                          List<String> locations, List<String> targetCompanies,
                          int maxPages, long delayMs) {
        this.jobSource = jobSource;
        this.seenCache = seenCache;
        this.jobRepository = jobRepository;
        this.profile = profile;
        this.locations = locations;
        this.targetCompanies = targetCompanies;
        this.maxPages = maxPages;
        this.delayMs = delayMs;
    }

    public int scrape() {
        int stored = 0;
        for (String location : locations) {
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
                        if (!matchesCompanyFilter(card.company())) {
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
        }
        return stored;
    }

    private boolean matchesCompanyFilter(String company) {
        if (targetCompanies.isEmpty()) {
            return true;
        }
        String lower = company.toLowerCase();
        return targetCompanies.stream()
                .anyMatch(target -> lower.contains(target.toLowerCase()));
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
