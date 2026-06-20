package com.jobtracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the Spring Boot application.
 *
 * {@code @EnableScheduling} turns on the {@code @Scheduled} job scraper.
 * The Java program lives separately in {@code com.jobtracker.console} and
 * is run on its own - Spring never touches it.
 */
@SpringBootApplication
@EnableScheduling
public class JobTrackerApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobTrackerApplication.class, args);
    }
}
