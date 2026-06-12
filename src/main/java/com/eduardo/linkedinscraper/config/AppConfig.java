package com.eduardo.linkedinscraper.config;

import com.eduardo.linkedinscraper.infrastructure.cache.JedisRedisOps;
import com.eduardo.linkedinscraper.infrastructure.cache.SeenCache;
import com.eduardo.linkedinscraper.infrastructure.cv.CvParser;
import com.eduardo.linkedinscraper.infrastructure.http.JdkHttpGetter;
import com.eduardo.linkedinscraper.infrastructure.http.JdkHttpPoster;
import com.eduardo.linkedinscraper.infrastructure.linkedin.LinkedInClient;
import com.eduardo.linkedinscraper.infrastructure.llm.JobRanker;
import com.eduardo.linkedinscraper.model.CvProfile;
import com.eduardo.linkedinscraper.repository.JobRepository;
import com.eduardo.linkedinscraper.service.RankerService;
import com.eduardo.linkedinscraper.service.ScraperService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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

    @Bean
    public ScraperService scraperService(
            LinkedInClient linkedInClient,
            SeenCache seenCache,
            JobRepository jobRepository,
            CvProfile cvProfile,
            @Value("${linkedin.location}") String location,
            @Value("${linkedin.max-pages:5}") int maxPages,
            @Value("${linkedin.delay-ms:1500}") long delayMs) {
        return new ScraperService(linkedInClient, seenCache, jobRepository,
                cvProfile, location, maxPages, delayMs);
    }

    @Bean
    public RankerService rankerService(
            JobRepository jobRepository,
            JobRanker jobRanker,
            CvProfile cvProfile) {
        return new RankerService(jobRepository, jobRanker, cvProfile);
    }
}
