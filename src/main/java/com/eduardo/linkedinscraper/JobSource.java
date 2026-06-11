package com.eduardo.linkedinscraper;

import java.util.List;

/** Source of job cards and details. Implemented by {@link LinkedInClient}. */
public interface JobSource {

    List<JobCard> search(String keywords, String location, int start);

    JobDetail detail(String jobId);
}
