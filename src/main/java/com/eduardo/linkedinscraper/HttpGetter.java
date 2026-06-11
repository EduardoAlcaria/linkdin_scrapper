package com.eduardo.linkedinscraper;

/** Fetches a URL and returns the response body. Injected for testability. */
public interface HttpGetter {

    String get(String url);
}
