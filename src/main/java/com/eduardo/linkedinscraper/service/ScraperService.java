package com.eduardo.linkedinscraper.service;

import com.eduardo.linkedinscraper.infrastructure.cache.SeenCache;
import com.eduardo.linkedinscraper.infrastructure.linkedin.JobFilter;
import com.eduardo.linkedinscraper.infrastructure.linkedin.JobSource;
import com.eduardo.linkedinscraper.model.CvProfile;
import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.JobCard;
import com.eduardo.linkedinscraper.model.JobDetail;
import com.eduardo.linkedinscraper.model.ScanConfig;
import com.eduardo.linkedinscraper.repository.JobRepository;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

public final class ScraperService {

    private static final Logger LOG = Logger.getLogger(ScraperService.class.getName());
    private static final int PAGE_SIZE = 25;

    // LinkedIn seniorities we never want regardless of scan type
    private static final Set<String> GLOBALLY_BLOCKED_SENIORITIES = Set.of("Director", "Executive");

    private final JobSource jobSource;
    private final SeenCache seenCache;
    private final JobRepository jobRepository;
    private final CvProfile profile;
    private final int maxPages;
    private final long delayMs;
    private final List<String> blacklist;
    private final int maxAgeDays;

    public ScraperService(JobSource jobSource, SeenCache seenCache,
                          JobRepository jobRepository, CvProfile profile,
                          int maxPages, long delayMs,
                          List<String> blacklist, int maxAgeDays) {
        this.jobSource = jobSource;
        this.seenCache = seenCache;
        this.jobRepository = jobRepository;
        this.profile = profile;
        this.maxPages = maxPages;
        this.delayMs = delayMs;
        this.blacklist = blacklist;
        this.maxAgeDays = maxAgeDays;
    }

    public int scrape(ScanConfig config) {
        int stored = 0;
        for (String location : config.locations()) {
            for (String keyword : profile.keywords()) {
                for (int page = 0; page < maxPages; page++) {
                    int start = page * PAGE_SIZE;
                    List<JobCard> cards = jobSource.search(keyword, location, start);
                    LOG.info("search(" + keyword + ", " + location + ", " + start + ") → " + cards.size() + " cards");
                    if (cards.isEmpty()) {
                        break;
                    }
                    for (JobCard card : cards) {
                        if (!JobFilter.isJavaBackend(card.title())) {
                            LOG.info("SKIP title-filter: " + card.title());
                            continue;
                        }
                        if (isBlacklisted(card.company())) {
                            LOG.info("SKIP blacklist: " + card.company());
                            continue;
                        }
                        if (!matchesCompanyFilter(card.company(), config.companies())) {
                            LOG.info("SKIP company-filter: " + card.company());
                            continue;
                        }
                        // card-location filter only applies when searching a specific city
                        if (!location.isBlank() && !config.allowedCardLocations().isEmpty()
                                && !matchesAny(card.location(), config.allowedCardLocations())) {
                            LOG.info("SKIP location-filter: card.loc=" + card.location() + " allowed=" + config.allowedCardLocations());
                            continue;
                        }
                        if (isTooOld(card.postedDate())) {
                            LOG.info("SKIP too-old: " + card.postedDate());
                            continue;
                        }
                        if (seenCache.isSeen(card.id())) {
                            LOG.info("SKIP seen: " + card.id());
                            continue;
                        }
                        LOG.info("DETAIL fetch: " + card.id() + " | " + card.title());
                        JobDetail detail = jobSource.detail(card.id());
                        if (!JobFilter.isJavaBackend(card.title(), detail.description())) {
                            LOG.info("SKIP detail-filter: " + card.title() + " | seniority=" + detail.seniority());
                            seenCache.markSeen(card.id());
                            continue;
                        }
                        if (GLOBALLY_BLOCKED_SENIORITIES.contains(detail.seniority())) {
                            seenCache.markSeen(card.id());
                            continue;
                        }
                        if (!config.allowedSeniorities().isEmpty()
                                && !matchesAny(detail.seniority(), config.allowedSeniorities())) {
                            seenCache.markSeen(card.id());
                            continue;
                        }
                        jobRepository.upsert(new Job(
                                card.id(), card.title(), card.company(), card.location(),
                                card.url(), card.postedDate(), detail.seniority(),
                                detail.employmentType(), detail.description(),
                                keyword, java.time.Instant.now().toString()));
                        seenCache.markSeen(card.id());
                        stored++;
                        sleep(delayMs);
                    }
                }
            }
        }
        return stored;
    }

    private boolean isBlacklisted(String company) {
        if (blacklist.isEmpty()) {
            return false;
        }
        String lower = company.toLowerCase();
        return blacklist.stream().anyMatch(b -> lower.contains(b.toLowerCase()));
    }

    private static boolean matchesCompanyFilter(String company, List<String> targetCompanies) {
        if (targetCompanies.isEmpty()) {
            return true;
        }
        String lower = company.toLowerCase();
        return targetCompanies.stream().anyMatch(t -> lower.contains(t.toLowerCase()));
    }

    private static boolean matchesAny(String value, List<String> options) {
        if (options.isEmpty()) {
            return true;
        }
        String lower = value.toLowerCase();
        return options.stream().anyMatch(o -> lower.contains(o.toLowerCase()));
    }

    private boolean isTooOld(String postedDate) {
        if (maxAgeDays <= 0 || postedDate == null || postedDate.isBlank()) {
            return false;
        }
        try {
            long age = ChronoUnit.DAYS.between(LocalDate.parse(postedDate), LocalDate.now());
            return age > maxAgeDays;
        } catch (DateTimeParseException e) {
            return false;
        }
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
