package com.eduardo.linkedinscraper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Client for LinkedIn's public guest jobs API. Returns job cards from search
 * and full detail per posting. HTTP is injected so it can be tested against
 * saved HTML fixtures without touching the network.
 */
public final class LinkedInClient implements JobSource {

    private static final String SEARCH_URL =
            "https://www.linkedin.com/jobs-guest/jobs/api/seeMoreJobPostings/search";
    private static final String DETAIL_URL =
            "https://www.linkedin.com/jobs-guest/jobs/api/jobPosting/";

    private final HttpGetter http;

    public LinkedInClient(HttpGetter http) {
        this.http = http;
    }

    @Override
    public List<JobCard> search(String keywords, String location, int start) {
        String url = SEARCH_URL
                + "?keywords=" + enc(keywords)
                + "&location=" + enc(location)
                + "&start=" + start;
        return parseCards(http.get(url));
    }

    @Override
    public JobDetail detail(String jobId) {
        String html = http.get(DETAIL_URL + jobId);
        Document doc = Jsoup.parse(html);
        Element descEl = doc.selectFirst(".description__text");
        if (descEl == null) {
            descEl = doc.selectFirst(".show-more-less-html__markup");
        }
        String description = descEl != null ? descEl.text() : "";

        String seniority = "";
        String employmentType = "";
        for (Element item : doc.select(".description__job-criteria-item")) {
            Element head = item.selectFirst(".description__job-criteria-subheader");
            Element val = item.selectFirst(".description__job-criteria-text");
            if (head == null || val == null) {
                continue;
            }
            String label = head.text().toLowerCase();
            if (label.contains("seniority")) {
                seniority = val.text();
            } else if (label.contains("employment")) {
                employmentType = val.text();
            }
        }
        return new JobDetail(description, seniority, employmentType);
    }

    private List<JobCard> parseCards(String html) {
        Document doc = Jsoup.parse(html);
        List<JobCard> cards = new ArrayList<>();
        for (Element card : doc.select("div.base-card")) {
            String urn = card.attr("data-entity-urn");
            String id = urn.isEmpty() ? "" : urn.substring(urn.lastIndexOf(':') + 1);
            if (id.isEmpty()) {
                continue;
            }
            cards.add(new JobCard(
                    id,
                    text(card, ".base-search-card__title"),
                    text(card, ".base-search-card__subtitle"),
                    text(card, ".job-search-card__location"),
                    attr(card, "a.base-card__full-link", "href"),
                    attr(card, "time", "datetime")));
        }
        return cards;
    }

    private static String text(Element parent, String selector) {
        Element el = parent.selectFirst(selector);
        return el != null ? el.text().trim() : "";
    }

    private static String attr(Element parent, String selector, String attr) {
        Element el = parent.selectFirst(selector);
        return el != null ? el.attr(attr).trim() : "";
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
