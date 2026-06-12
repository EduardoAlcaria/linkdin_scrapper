package com.eduardo.linkedinscraper;

import com.eduardo.linkedinscraper.infrastructure.http.HttpPoster;
import com.eduardo.linkedinscraper.infrastructure.llm.JobRanker;
import com.eduardo.linkedinscraper.model.CvProfile;
import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.RankResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class JobRankerTest {

    private static final String OLLAMA_RESPONSE = """
            {"model":"jobranker","response":"{\\"score\\":85,\\"reason\\":\\"Strong Spring Boot and Kafka match\\",\\"verdict\\":\\"strong_match\\"}","done":true}
            """;

    private static CvProfile profile() {
        return new CvProfile(
                List.of("Java Backend"),
                List.of("java", "spring"),
                "java spring boot kafka aws backend engineer");
    }

    private static Job job() {
        return new Job("1", "Java Backend Engineer", "ACT Digital",
                "Porto Alegre", "url", "2026-06-01",
                "Mid-Senior", "Full-time",
                "We need Java 21 with Spring Boot, Kafka, and AWS experience.",
                "Java Backend", "2026-06-11T00:00:00Z");
    }

    @Test
    void parsesScoreAndVerdict() {
        HttpPoster poster = mock(HttpPoster.class);
        when(poster.post(anyString(), anyString())).thenReturn(OLLAMA_RESPONSE);

        RankResult result = new JobRanker(poster, "http://localhost:11434", "jobranker")
                .rank(profile(), job());

        assertEquals(85, result.score());
        assertEquals("strong_match", result.verdict());
        assertTrue(result.reason().contains("Spring Boot"));
    }

    @Test
    void promptContainsJobDescriptionAndResumeText() {
        HttpPoster poster = mock(HttpPoster.class);
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        when(poster.post(anyString(), bodyCaptor.capture())).thenReturn(OLLAMA_RESPONSE);

        new JobRanker(poster, "http://localhost:11434", "jobranker").rank(profile(), job());

        String body = bodyCaptor.getValue();
        assertTrue(body.contains("Spring Boot"), "prompt must include job description");
        assertTrue(body.contains("Java Backend Engineer"), "prompt must include job title");
        assertTrue(body.contains("kafka"), "prompt must include resume text");
    }

    @Test
    void sendsRequestToCorrectEndpoint() {
        HttpPoster poster = mock(HttpPoster.class);
        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(poster.post(urlCaptor.capture(), anyString())).thenReturn(OLLAMA_RESPONSE);

        new JobRanker(poster, "http://localhost:11434", "jobranker").rank(profile(), job());

        assertEquals("http://localhost:11434/api/generate", urlCaptor.getValue());
    }
}
