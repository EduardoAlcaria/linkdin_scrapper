package com.eduardo.linkedinscraper;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** CLI entry point. Reads cv.tex, scrapes Java-backend jobs, stores them. */
public final class Scraper {

    private static final int PAGE_SIZE = 25;

    private Scraper() {
    }

    /**
     * Runs one scrape pass over all keywords.
     *
     * @return number of new Java-backend jobs stored.
     */
    public static int runScrape(List<String> keywords, String location,
                                JobSource client, SeenCache cache, JobStore store,
                                int maxPages, long delayMs) {
        int stored = 0;
        for (String keyword : keywords) {
            for (int page = 0; page < maxPages; page++) {
                int start = page * PAGE_SIZE;
                List<JobCard> cards = client.search(keyword, location, start);
                if (cards.isEmpty()) {
                    break;
                }
                for (JobCard card : cards) {
                    if (!JobFilter.isJavaBackend(card.title())) {
                        continue;
                    }
                    if (cache.isSeen(card.id())) {
                        continue;
                    }
                    JobDetail detail = client.detail(card.id());
                    if (!JobFilter.isJavaBackend(card.title(), detail.description())) {
                        cache.markSeen(card.id());
                        continue;
                    }
                    store.upsert(new Job(
                            card.id(), card.title(), card.company(), card.location(),
                            card.url(), card.postedDate(), detail.seniority(),
                            detail.employmentType(), detail.description(),
                            keyword, Instant.now().toString()));
                    cache.markSeen(card.id());
                    stored++;
                    sleep(delayMs);
                }
            }
        }
        return stored;
    }

    /**
     * Ranks all unranked jobs in the store using the local LLM.
     *
     * @return number of jobs newly ranked.
     */
    public static int runRank(CvProfile profile, JobStore store, Ranker ranker) {
        Set<String> alreadyRanked = store.rankedJobIds();
        List<Job> toRank = store.allJobs().stream()
                .filter(j -> !alreadyRanked.contains(j.id()))
                .toList();
        int count = 0;
        for (Job job : toRank) {
            RankResult result = ranker.rank(profile, job);
            store.saveRanking(job.id(), result);
            count++;
        }
        return count;
    }

    public static void main(String[] args) {
        Map<String, String> opt = parseArgs(args);
        String cv = opt.getOrDefault("cv", "cv.tex");
        String location = opt.getOrDefault("location", "Brazil");
        String db = opt.getOrDefault("db", "jobs.db");
        int maxPages = Integer.parseInt(opt.getOrDefault("max-pages", "5"));
        long delayMs = (long) (Double.parseDouble(opt.getOrDefault("delay", "1.5")) * 1000);
        String redisHost = opt.getOrDefault("redis-host", "localhost");
        int redisPort = Integer.parseInt(opt.getOrDefault("redis-port", "6379"));

        CvProfile profile = CvParser.parse(cv);
        boolean rankMode = opt.containsKey("rank");

        if (rankMode) {
            String ollamaUrl = opt.getOrDefault("ollama-url", "http://localhost:11434");
            String model = opt.getOrDefault("model", "jobranker");
            try (JobStore store = new JobStore("jdbc:sqlite:" + db)) {
                JobRanker ranker = new JobRanker(new JdkHttpPoster(), ollamaUrl, model);
                System.out.println("Ranking unranked jobs in " + db + " ...");
                int count = runRank(profile, store, ranker);
                System.out.println("Ranked " + count + " jobs.");
                List<RankedJob> top = store.rankedJobs();
                System.out.println("\nTop 10 matches:");
                top.stream().limit(10).forEach(r ->
                        System.out.printf("  [%3d] %-50s | %s | %s%n",
                                r.score(), r.job().title(), r.job().company(), r.verdict()));
            }
            return;
        }

        System.out.println("Searching keywords: " + profile.keywords());
        LinkedInClient client = new LinkedInClient(new JdkHttpGetter(3));
        try (JedisRedisOps redis = new JedisRedisOps(redisHost, redisPort);
             JobStore store = new JobStore("jdbc:sqlite:" + db)) {
            SeenCache cache = new SeenCache(redis);
            int count = runScrape(profile.keywords(), location, client, cache,
                    store, maxPages, delayMs);
            System.out.println("Stored " + count + " new Java-backend jobs into " + db);
        }
    }

    /** Parses {@code --key value} and {@code --key=value} pairs. */
    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> opt = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if (!a.startsWith("--")) {
                continue;
            }
            String key = a.substring(2);
            int eq = key.indexOf('=');
            if (eq >= 0) {
                opt.put(key.substring(0, eq), key.substring(eq + 1));
            } else if (i + 1 < args.length) {
                opt.put(key, args[++i]);
            }
        }
        return opt;
    }

    private static void sleep(long ms) {
        if (ms <= 0) {
            return;
        }
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
