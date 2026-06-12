package com.eduardo.linkedinscraper.infrastructure.llm;

import com.eduardo.linkedinscraper.infrastructure.http.HttpPoster;
import com.eduardo.linkedinscraper.model.CvProfile;
import com.eduardo.linkedinscraper.model.Job;
import com.eduardo.linkedinscraper.model.RankResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public final class JobRanker implements Ranker {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final HttpPoster poster;
    private final String ollamaBaseUrl;
    private final String model;

    public JobRanker(HttpPoster poster, String ollamaBaseUrl, String model) {
        this.poster = poster;
        this.ollamaBaseUrl = ollamaBaseUrl;
        this.model = model;
    }

    @Override
    public RankResult rank(CvProfile profile, Job job) {
        String prompt = buildPrompt(profile, job);
        String requestBody = buildRequest(prompt);
        String response = poster.post(ollamaBaseUrl + "/api/generate", requestBody);
        return parseResponse(response);
    }

    private String buildPrompt(CvProfile profile, Job job) {
        return "CANDIDATE RESUME (plain text):\n"
                + profile.resumeText()
                + "\n\nJOB TO EVALUATE:\n"
                + "Title: " + job.title() + "\n"
                + "Company: " + job.company() + "\n"
                + "Location: " + job.location() + "\n"
                + "Seniority: " + job.seniority() + "\n"
                + "Description: " + job.description()
                + "\n\nScore this job for the candidate. Respond with JSON only.";
    }

    private String buildRequest(String prompt) {
        try {
            return MAPPER.writeValueAsString(MAPPER.createObjectNode()
                    .put("model", model)
                    .put("prompt", prompt)
                    .put("format", "json")
                    .put("stream", false));
        } catch (Exception e) {
            throw new RuntimeException("Failed to build Ollama request", e);
        }
    }

    private RankResult parseResponse(String responseBody) {
        try {
            JsonNode root = MAPPER.readTree(responseBody);
            String inner = root.get("response").asText();
            JsonNode result = MAPPER.readTree(inner);
            int score = result.path("score").asInt(0);
            String reason = result.path("reason").asText("");
            String verdict = result.path("verdict").asText("no_match");
            return new RankResult(score, reason, verdict);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Ollama response: " + responseBody, e);
        }
    }
}
