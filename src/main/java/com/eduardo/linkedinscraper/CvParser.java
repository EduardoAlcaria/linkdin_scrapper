package com.eduardo.linkedinscraper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Reads a .tex resume and yields Java-backend search keywords plus filter terms.
 * The .tex is the single source of truth; parsing confirms it is Java-centric.
 */
public final class CvParser {

    // Curated Java-backend search keywords fed to LinkedIn's guest search.
    private static final List<String> KEYWORDS = List.of(
            "Java Backend",
            "Java Developer",
            "Backend Engineer",
            "Spring Boot");

    // Lowercase signal terms used by the job filter.
    private static final List<String> FILTER_TERMS = List.of(
            "java",
            "spring",
            "backend",
            "microservices");

    private CvParser() {
    }

    public static CvProfile parse(String path) {
        String text;
        try {
            text = Files.readString(Path.of(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // Strip common LaTeX noise, then scan the raw words.
        String plain = text.replaceAll("\\\\[a-zA-Z]+\\*?", " ")
                .replaceAll("[{}\\\\&%$#~^_]", " ")
                .toLowerCase();
        if (!plain.contains("java")) {
            throw new IllegalArgumentException(
                    "Resume is not Java-centric: 'java' not found in .tex");
        }
        return new CvProfile(KEYWORDS, FILTER_TERMS, plain.trim());
    }
}
