package com.eduardo.linkedinscraper.service;

import com.eduardo.linkedinscraper.infrastructure.llm.Ranker;
import com.eduardo.linkedinscraper.model.CvProfile;
import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.RankResult;
import com.eduardo.linkedinscraper.repository.JobRepository;

import java.util.List;
import java.util.Set;

public final class RankerService {

    private final JobRepository jobRepository;
    private final Ranker ranker;
    private final CvProfile profile;

    public RankerService(JobRepository jobRepository, Ranker ranker, CvProfile profile) {
        this.jobRepository = jobRepository;
        this.ranker = ranker;
        this.profile = profile;
    }

    public int rank() {
        Set<String> alreadyRanked = jobRepository.rankedJobIds();
        List<Job> toRank = jobRepository.allJobs().stream()
                .filter(j -> !alreadyRanked.contains(j.id()))
                .toList();
        int count = 0;
        for (Job job : toRank) {
            RankResult result = ranker.rank(profile, job);
            jobRepository.saveRanking(job.id(), result);
            count++;
        }
        return count;
    }
}
