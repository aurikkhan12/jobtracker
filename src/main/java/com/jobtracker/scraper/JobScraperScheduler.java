package com.jobtracker.scraper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Phase 4 - runs the scraper automatically on a schedule.
 *
 * Timings come from application.properties (scraper.initial-delay-millis / scraper.interval-millis)
 * so they can be tuned without recompiling, and pushed far out in tests so no network call happens
 * during a build. Any unexpected error is swallowed and logged so a single bad run does not stop
 * future runs.
 */
@Component
public class JobScraperScheduler {

    private static final Logger log = LoggerFactory.getLogger(JobScraperScheduler.class);

    private final JobScraperService scraperService;

    public JobScraperScheduler(JobScraperService scraperService) {
        this.scraperService = scraperService;
    }

    @Scheduled(initialDelayString = "${scraper.initial-delay-millis:5000}",
            fixedDelayString = "${scraper.interval-millis:3600000}")
    public void scheduledScrape() {
        if (!scraperService.isConfigured()) {
            log.info("Skipping scheduled job search - Adzuna API keys not configured.");
            return;
        }
        try {
            ScrapeResult result = scraperService.scrape();
            log.info("Scheduled job search finished: {}", result.message());
        } catch (Exception e) {
            log.error("Scheduled job search failed unexpectedly", e);
        }
    }
}
