package com.jobtracker.scraper;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Phase 4 - lets you see scraped jobs and trigger a scrape on demand without waiting for the
 * schedule.
 *
 *   GET  /api/scraper/jobs   list everything scraped so far (newest first)
 *   POST /api/scraper/run    scrape right now and report what happened
 */
@RestController
@RequestMapping("/api/scraper")
public class JobScraperController {

    private final JobScraperService scraperService;
    private final ScrapedJobRepository repository;

    public JobScraperController(JobScraperService scraperService, ScrapedJobRepository repository) {
        this.scraperService = scraperService;
        this.repository = repository;
    }

    @GetMapping("/jobs")
    public List<ScrapedJob> getScrapedJobs() {
        return repository.findAllByOrderByScrapedAtDesc();
    }

    @PostMapping("/run")
    public ScrapeResult runNow() {
        return scraperService.scrape();
    }
}
