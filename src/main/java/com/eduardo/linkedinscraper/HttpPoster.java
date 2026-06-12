package com.eduardo.linkedinscraper;

/** POSTs a JSON body to a URL and returns the response body. Injected for testability. */
public interface HttpPoster {

    String post(String url, String body);
}
