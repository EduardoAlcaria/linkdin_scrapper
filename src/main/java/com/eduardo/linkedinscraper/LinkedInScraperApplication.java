package com.eduardo.linkedinscraper;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class LinkedInScraperApplication {

    public static void main(String[] args) {
        SpringApplication.run(LinkedInScraperApplication.class, args);
    }
}
