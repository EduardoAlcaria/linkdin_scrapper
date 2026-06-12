package com.eduardo.linkedinscraper.infrastructure.http;

public interface HttpPoster {

    String post(String url, String body);
}
