package com.eduardo.linkedinscraper.infrastructure.http;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.logging.Logger;

public final class JdkHttpGetter implements HttpGetter {

    private static final Logger LOG = Logger.getLogger(JdkHttpGetter.class.getName());

    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .version(HttpClient.Version.HTTP_1_1)
            .build();
    private final int maxRetries;

    public JdkHttpGetter(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    @Override
    public String get(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7")
                .header("Referer", "https://www.linkedin.com/")
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();

        long backoffMs = 2000;
        for (int attempt = 0; attempt < maxRetries; attempt++) {
            try {
                HttpResponse<String> resp =
                        client.send(request, HttpResponse.BodyHandlers.ofString());
                int status = resp.statusCode();
                if (status == 429 || status >= 500) {
                    LOG.warning("HTTP " + status + " on " + url + " — retrying");
                    sleep(backoffMs);
                    backoffMs *= 2;
                    continue;
                }
                if (status >= 400) {
                    LOG.warning("HTTP " + status + " on " + url + " — skipping");
                    return "";
                }
                return resp.body();
            } catch (java.io.IOException e) {
                sleep(backoffMs);
                backoffMs *= 2;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "";
            }
        }
        return "";
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
