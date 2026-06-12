package com.eduardo.linkedinscraper.model;

import java.util.List;

public record CvProfile(List<String> keywords, List<String> filterTerms, String resumeText) {
}
