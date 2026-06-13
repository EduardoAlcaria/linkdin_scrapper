package com.eduardo.linkedinscraper;

import com.eduardo.linkedinscraper.infrastructure.cv.CvParser;
import com.eduardo.linkedinscraper.model.CvProfile;
import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CvParserTest {

    private static final String SAMPLE = """
            \\section{Technical Skills}
            \\textbf{Backend:} & Java 8--21, Spring Boot 3.5+, RESTful APIs \\\\
            \\textbf{Messaging:} & Kafka, RabbitMQ, Redis \\\\
            """;

    @Test
    void parsesJavaKeywords(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        Path f = dir.resolve("cv.tex");
        Files.writeString(f, SAMPLE);
        CvProfile profile = CvParser.parse(f.toString());
        assertTrue(profile.keywords().contains("Java Backend"));
        assertTrue(profile.keywords().stream().anyMatch(k -> k.contains("Spring Boot")));
        assertTrue(profile.filterTerms().stream().anyMatch(t -> t.contains("java")));
    }

    @Test
    void rejectsNonJavaResume(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        Path f = dir.resolve("cv.tex");
        Files.writeString(f, "\\section{Skills} Python, Django, React");
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class, () -> CvParser.parse(f.toString()));
        assertTrue(ex.getMessage().toLowerCase().contains("java"));
    }
}
