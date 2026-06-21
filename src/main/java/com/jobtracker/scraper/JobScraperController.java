package com.jobtracker.scraper;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Phase 4 - endpoints for the job search.
 *
 *   GET  /api/scraper/jobs                        listings found so far (newest first)
 *   POST /api/scraper/run?location=&keywords=     search now with the given filters
 *   GET  /api/scraper/status                      whether the API is configured + the default filters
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
    public ScrapeResult runNow(@RequestParam(required = false) String location,
                               @RequestParam(required = false) String keywords) {
        return scraperService.scrape(location, keywords);
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of(
                "configured", scraperService.isConfigured(),
                "defaultLocation", scraperService.defaultLocation(),
                "defaultKeywords", scraperService.defaultKeywords());
    }
}
