package com.eduardo.linkedinscraper.infrastructure.llm;

import com.eduardo.linkedinscraper.model.CvProfile;
import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.RankResult;

public interface Ranker {

    RankResult rank(CvProfile profile, Job job);
}
