package com.eduardo.linkedinscraper;

import java.util.List;

/** Search keywords and Java-backend filter terms derived from a .tex resume. */
public record CvProfile(List<String> keywords, List<String> filterTerms) {
}
