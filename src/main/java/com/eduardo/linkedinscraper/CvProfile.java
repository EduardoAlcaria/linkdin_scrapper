package com.eduardo.linkedinscraper;

import java.util.List;

/** Search keywords, filter terms, and cleaned resume text derived from a .tex file. */
public record CvProfile(List<String> keywords, List<String> filterTerms, String resumeText) {
}
