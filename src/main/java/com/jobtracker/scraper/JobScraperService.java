package com.jobtracker.scraper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * Phase 4 - fetches a job-board page with Jsoup, parses the listings out of the HTML, and saves
 * the new ones (skipping any it has seen before).
 *
 * The hard part of scraping is not the happy path - it is everything that can go wrong: the site
 * is down, slow, blocks the request, or quietly changes its HTML. Each of those is handled here
 * by logging and returning a {@link ScrapeResult} instead of letting an exception escape.
 */
@Service
public class JobScraperService {

    private static final Logger log = LoggerFactory.getLogger(JobScraperService.class);

    private final ScrapedJobRepository repository;
    private final String sourceUrl;
    private final int timeoutMillis;

    public JobScraperService(ScrapedJobRepository repository,
                             @Value("${scraper.source-url}") String sourceUrl,
                             @Value("${scraper.timeout-millis:10000}") int timeoutMillis) {
        this.repository = repository;
        this.sourceUrl = sourceUrl;
        this.timeoutMillis = timeoutMillis;
    }

    public ScrapeResult scrape() {
        log.info("Scraping jobs from {}", sourceUrl);

        Document document;
        try {
            document = Jsoup.connect(sourceUrl)
                    .userAgent("JobTracker/1.0 (personal learning project)")
                    .timeout(timeoutMillis)
                    .get();
        } catch (IOException e) {
            // Site down, timed out, DNS failure, blocked, non-2xx status, etc.
            log.warn("Could not reach {}: {}", sourceUrl, e.getMessage());
            return ScrapeResult.failure("Could not reach the source: " + e.getMessage());
        }

        Elements cards = document.select("div.card-content");
        if (cards.isEmpty()) {
            // The request succeeded but nothing matched our selector - almost always means the
            // site changed its HTML layout. Treat it as a handled failure, not a crash.
            log.warn("No job cards found at {} - the page layout may have changed.", sourceUrl);
            return ScrapeResult.failure("No job listings found - the page layout may have changed.");
        }

        int found = 0;
        int saved = 0;
        int skipped = 0;
        for (Element card : cards) {
            ScrapedJob job = parseCard(card);
            if (job == null) {
                // A single malformed card should not abort the whole run.
                continue;
            }
            found++;
            if (repository.existsByUrl(job.getUrl())) {
                skipped++;
            } else {
                try {
                    repository.save(job);
                    saved++;
                } catch (DataIntegrityViolationException e) {
                    // A concurrent run (e.g. the scheduler firing while a manual /run is in flight)
                    // inserted this same URL between the existsByUrl check above and this save. The
                    // unique constraint did its job; count it as already-seen instead of failing the
                    // whole scrape. (Each save() is its own transaction, so the loop can continue.)
                    skipped++;
                }
            }
        }

        String message = String.format("Found %d job(s): %d new, %d already seen.", found, saved, skipped);
        log.info(message);
        return new ScrapeResult(true, found, saved, skipped, message);
    }

    private ScrapedJob parseCard(Element card) {
        String title = textOf(card, "h2.title");
        String company = textOf(card, "h3.company");
        String location = textOf(card, "p.location");
        String postedDate = card.select("time").attr("datetime");
        // abs:href resolves relative links against the page's base URI, so the stored URL is
        // always absolute even if the source site uses relative hrefs.
        String url = card.select("a:contains(Apply)").attr("abs:href");

        if (title.isBlank() || url.isBlank()) {
            // Without at least a title and a link the record is not worth keeping.
            return null;
        }
        return new ScrapedJob(title, company, location, postedDate, url);
    }

    private String textOf(Element card, String cssSelector) {
        Element element = card.selectFirst(cssSelector);
        return element == null ? "" : element.text().trim();
    }
}
