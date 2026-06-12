package com.eduardo.linkedinscraper.infrastructure.linkedin;

import com.eduardo.linkedinscraper.model.JobCard;
import com.eduardo.linkedinscraper.model.JobDetail;

import java.util.List;

public interface JobSource {

    List<JobCard> search(String keywords, String location, int start);

    JobDetail detail(String jobId);
}
