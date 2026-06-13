package com.eduardo.linkedinscraper.controller;

import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.RankedJob;
import com.eduardo.linkedinscraper.model.ScanConfig;
import com.eduardo.linkedinscraper.repository.JobRepository;
import com.eduardo.linkedinscraper.service.RankerService;
import com.eduardo.linkedinscraper.service.ScraperService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class JobController {

    private final ScraperService scraperService;
    private final RankerService rankerService;
    private final JobRepository jobRepository;
    private final ScanConfig localScan;
    private final ScanConfig remoteScan;
    private final ScanConfig bigtechScan;

    public JobController(ScraperService scraperService, RankerService rankerService,
                         JobRepository jobRepository,
                         @Qualifier("localScan") ScanConfig localScan,
                         @Qualifier("remoteScan") ScanConfig remoteScan,
                         @Qualifier("bigtechScan") ScanConfig bigtechScan) {
        this.scraperService = scraperService;
        this.rankerService = rankerService;
        this.jobRepository = jobRepository;
        this.localScan = localScan;
        this.remoteScan = remoteScan;
        this.bigtechScan = bigtechScan;
    }

    /** Porto Alegre only, no company filter. */
    @PostMapping("/scrape/local")
    public Map<String, Integer> scrapeLocal() {
        return Map.of("scraped", scraperService.scrape(localScan.locations(), localScan.companies()));
    }

    /** Global / remote, no company filter. */
    @PostMapping("/scrape/remote")
    public Map<String, Integer> scrapeRemote() {
        return Map.of("scraped", scraperService.scrape(remoteScan.locations(), remoteScan.companies()));
    }

    /** Big-tech companies, Porto Alegre + global. */
    @PostMapping("/scrape/bigtech")
    public Map<String, Integer> scrapeBigtech() {
        return Map.of("scraped", scraperService.scrape(bigtechScan.locations(), bigtechScan.companies()));
    }

    /** Runs all three scans in sequence. */
    @PostMapping("/scrape")
    public Map<String, Object> scrapeAll() {
        int local = scraperService.scrape(localScan.locations(), localScan.companies());
        int remote = scraperService.scrape(remoteScan.locations(), remoteScan.companies());
        int bigtech = scraperService.scrape(bigtechScan.locations(), bigtechScan.companies());
        return Map.of("local", local, "remote", remote, "bigtech", bigtech,
                "total", local + remote + bigtech);
    }

    @PostMapping("/rank")
    public Map<String, Integer> rank() {
        int count = rankerService.rank();
        return Map.of("ranked", count);
    }

    @GetMapping("/jobs")
    public List<Job> jobs() {
        return jobRepository.allJobs();
    }

    @GetMapping("/jobs/ranked")
    public List<RankedJob> rankedJobs() {
        return jobRepository.rankedJobs();
    }

    @GetMapping("/jobs/{id}")
    public ResponseEntity<Job> jobById(@PathVariable("id") String id) {
        return jobRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
