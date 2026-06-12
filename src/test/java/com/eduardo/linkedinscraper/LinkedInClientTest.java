package com.eduardo.linkedinscraper;

import com.eduardo.linkedinscraper.infrastructure.http.HttpGetter;
import com.eduardo.linkedinscraper.infrastructure.linkedin.LinkedInClient;
import com.eduardo.linkedinscraper.model.JobCard;
import com.eduardo.linkedinscraper.model.JobDetail;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LinkedInClientTest {

    static class FakeHttp implements HttpGetter {
        final String body;
        final List<String> calls = new ArrayList<>();

        FakeHttp(String body) {
            this.body = body;
        }

        @Override
        public String get(String url) {
            calls.add(url);
            return body;
        }
    }

    private static String fixture(String name) throws IOException {
        try (var in = LinkedInClientTest.class.getResourceAsStream("/fixtures/" + name)) {
            assertNotNull(in, "fixture missing: " + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void searchParsesCards() throws IOException {
        LinkedInClient client = new LinkedInClient(new FakeHttp(fixture("search_cards.html")));
        List<JobCard> cards = client.search("Java Backend", "Brazil", 0);
        assertEquals(2, cards.size());
        JobCard first = cards.get(0);
        assertEquals("3700000001", first.id());
        assertEquals("Java Backend Engineer", first.title());
        assertEquals("ACT Digital", first.company());
        assertEquals("Porto Alegre, Brazil", first.location());
        assertTrue(first.url().endsWith("/3700000001/"));
        assertEquals("2026-06-01", first.postedDate());
    }

    @Test
    void searchBuildsExpectedUrl() {
        FakeHttp http = new FakeHttp("<html></html>");
        LinkedInClient client = new LinkedInClient(http);
        client.search("Java Backend", "Porto Alegre", 25);
        String url = http.calls.get(0);
        assertTrue(url.contains("seeMoreJobPostings/search"));
        assertTrue(url.contains("keywords=Java+Backend") || url.contains("keywords=Java%20Backend"));
        assertTrue(url.contains("start=25"));
    }

    @Test
    void detailParsesDescriptionAndCriteria() throws IOException {
        LinkedInClient client = new LinkedInClient(new FakeHttp(fixture("job_detail.html")));
        JobDetail detail = client.detail("3700000001");
        assertTrue(detail.description().contains("Spring Boot"));
        assertEquals("Mid-Senior level", detail.seniority());
        assertEquals("Full-time", detail.employmentType());
    }
}
