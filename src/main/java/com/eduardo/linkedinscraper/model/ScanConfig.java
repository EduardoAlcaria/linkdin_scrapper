package com.eduardo.linkedinscraper.model;

import java.util.List;

/**
 * @param locations           LinkedIn search locations (empty string = global)
 * @param companies           required company substrings (empty = no filter)
 * @param allowedCardLocations only accept cards whose location contains one of these
 *                            (empty = no filter; filter skipped for global/empty searches)
 * @param allowedSeniorities  only accept detail seniority matching one of these
 *                            (empty = no filter)
 */
public record ScanConfig(
        List<String> locations,
        List<String> companies,
        List<String> allowedCardLocations,
        List<String> allowedSeniorities) {
}
