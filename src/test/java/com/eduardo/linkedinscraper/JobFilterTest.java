package com.eduardo.linkedinscraper;

import com.eduardo.linkedinscraper.infrastructure.linkedin.JobFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class JobFilterTest {

    @ParameterizedTest
    @CsvSource({
            "'Java Backend Engineer', true",
            "'Desenvolvedor Java (Spring Boot)', true",
            "'Backend Developer - Java/Microservices', true",
            "'Senior Java Software Engineer', true",
            "'Frontend Developer (React)', false",
            "'Python Backend Engineer', false",
            "'JavaScript Node.js Developer', false",
            "'.NET Backend Developer', false",
            "'Product Manager', false"
    })
    void isJavaBackendByTitle(String title, boolean expected) {
        assertEquals(expected, JobFilter.isJavaBackend(title));
    }

    @Test
    void descriptionFallbackWhenTitleAmbiguous() {
        assertTrue(JobFilter.isJavaBackend(
                "Backend Engineer", "Strong Spring Boot and Java 17 required"));
    }
}
