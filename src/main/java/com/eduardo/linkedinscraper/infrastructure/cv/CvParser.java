package com.eduardo.linkedinscraper.infrastructure.cv;

import com.eduardo.linkedinscraper.model.CvProfile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CvParser {

    private static final List<String> KEYWORDS = List.of(
            "Java Backend",
            "Java Developer",
            "Junior Java Developer",
            "Backend Engineer Java",
            "Spring Boot Developer",
            "Java Engineer");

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
