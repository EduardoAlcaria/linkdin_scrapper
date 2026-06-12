package com.eduardo.linkedinscraper;

/** Scores a job against a candidate profile. */
public interface Ranker {

    RankResult rank(CvProfile profile, Job job);
}
