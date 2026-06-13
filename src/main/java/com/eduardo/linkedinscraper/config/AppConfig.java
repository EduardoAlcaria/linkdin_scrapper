package com.eduardo.linkedinscraper.config;

import com.eduardo.linkedinscraper.infrastructure.cache.JedisRedisOps;
import com.eduardo.linkedinscraper.infrastructure.cache.SeenCache;
import com.eduardo.linkedinscraper.infrastructure.cv.CvParser;
import com.eduardo.linkedinscraper.infrastructure.http.JdkHttpGetter;
import com.eduardo.linkedinscraper.infrastructure.http.JdkHttpPoster;
import com.eduardo.linkedinscraper.infrastructure.linkedin.LinkedInClient;
import com.eduardo.linkedinscraper.infrastructure.llm.JobRanker;
import com.eduardo.linkedinscraper.model.CvProfile;
import com.eduardo.linkedinscraper.model.ScanConfig;
import com.eduardo.linkedinscraper.repository.JobRepository;
import com.eduardo.linkedinscraper.service.RankerService;
import com.eduardo.linkedinscraper.service.ScraperService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
public class AppConfig {

    @Bean
    public CvProfile cvProfile(@Value("${cv.path}") String cvPath) {
        return CvParser.parse(cvPath);
    }

    @Bean
    public JdkHttpGetter httpGetter() {
        return new JdkHttpGetter(3);
    }

    @Bean
    public LinkedInClient linkedInClient(JdkHttpGetter httpGetter) {
        return new LinkedInClient(httpGetter);
    }

    @Bean
    public JedisRedisOps jedisRedisOps(
            @Value("${redis.host}") String host,
            @Value("${redis.port}") int port) {
        return new JedisRedisOps(host, port);
    }

    @Bean
    public SeenCache seenCache(JedisRedisOps jedisRedisOps) {
        return new SeenCache(jedisRedisOps);
    }

    @Bean
    public JobRepository jobRepository(@Value("${sqlite.path}") String sqlitePath) {
        return new JobRepository("jdbc:sqlite:" + sqlitePath);
    }

    @Bean
    public JdkHttpPoster httpPoster() {
        return new JdkHttpPoster();
    }

    @Bean
    public JobRanker jobRanker(
            JdkHttpPoster httpPoster,
            @Value("${ollama.url}") String ollamaUrl,
            @Value("${ollama.model}") String model) {
        return new JobRanker(httpPoster, ollamaUrl, model);
    }

    // --- scan configs ---

    @Bean("localScan")
    public ScanConfig localScan(
            @Value("${linkedin.scan.local.locations:Porto Alegre}") String locs) {
        return new ScanConfig(parseList(locs), List.of(), List.of("Porto Alegre"), List.of());
    }

    @Bean("remoteScan")
    public ScanConfig remoteScan(
            @Value("${linkedin.scan.remote.locations:}") String locs) {
        return new ScanConfig(parseList(locs), List.of(), List.of(), List.of());
    }

    @Bean("bigtechScan")
    public ScanConfig bigtechScan(
            @Value("${linkedin.scan.bigtech.locations:,Porto Alegre}") String locs,
            @Value("${linkedin.scan.bigtech.companies:IBM,Meta,Microsoft,Amazon,Google,Apple,Oracle,SAP,Accenture,Thoughtworks}") String cos,
            @Value("${linkedin.scan.bigtech.allowedSeniorities:Entry level,Associate,Mid-Senior level,Not Applicable}") String seniorities) {
        return new ScanConfig(
                parseList(locs),
                parseList(cos),
                List.of("Porto Alegre"),   // city search: only Porto Alegre cards; global search: no filter
                parseList(seniorities));
    }

    // --- services ---

    @Bean
    public ScraperService scraperService(
            LinkedInClient linkedInClient,
            SeenCache seenCache,
            JobRepository jobRepository,
            CvProfile cvProfile,
            @Value("${linkedin.max-pages:5}") int maxPages,
            @Value("${linkedin.delay-ms:1500}") long delayMs,
            @Value("${linkedin.blacklist:BairesDev,SOUTH SYSTEM}") String blacklistStr,
            @Value("${linkedin.max-age-days:45}") int maxAgeDays) {
        return new ScraperService(linkedInClient, seenCache, jobRepository, cvProfile,
                maxPages, delayMs, parseList(blacklistStr), maxAgeDays);
    }

    @Bean
    public RankerService rankerService(
            JobRepository jobRepository,
            JobRanker jobRanker,
            CvProfile cvProfile) {
        return new RankerService(jobRepository, jobRanker, cvProfile);
    }

    private static List<String> parseList(String csv) {
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .collect(Collectors.toList());
    }
}
