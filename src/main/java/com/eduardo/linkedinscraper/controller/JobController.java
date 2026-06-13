package com.eduardo.linkedinscraper.controller;

import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.RankedJob;
import com.eduardo.linkedinscraper.repository.JobRepository;
import com.eduardo.linkedinscraper.service.RankerService;
import com.eduardo.linkedinscraper.service.ScraperService;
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

    public JobController(ScraperService scraperService, RankerService rankerService,
                         JobRepository jobRepository) {
        this.scraperService = scraperService;
        this.rankerService = rankerService;
        this.jobRepository = jobRepository;
    }

    @PostMapping("/scrape")
    public Map<String, Integer> scrape() {
        int count = scraperService.scrape();
        return Map.of("scraped", count);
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
