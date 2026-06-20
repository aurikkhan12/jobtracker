package com.jobtracker.scraper;

/**
 * The outcome of one scrape run, returned instead of throwing so that callers
 * (the scheduler and the manual-trigger endpoint) can report what happened.
 *
 * @param success whether the source was reached and parsed
 * @param found   how many listings were parsed from the page
 * @param saved   how many were new and stored
 * @param skipped how many were duplicates already in the database
 * @param message a human-readable summary
 */
public record ScrapeResult(boolean success, int found, int saved, int skipped, String message) {

    public static ScrapeResult failure(String message) {
        return new ScrapeResult(false, 0, 0, 0, message);
    }
}
