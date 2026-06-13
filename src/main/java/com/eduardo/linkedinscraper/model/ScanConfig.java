package com.eduardo.linkedinscraper.model;

import java.util.List;

public record ScanConfig(List<String> locations, List<String> companies) {
}
