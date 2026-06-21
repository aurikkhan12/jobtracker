package com.jobtracker.scraper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Phase 4 - fetches real job listings from the Adzuna jobs API, filtered by location and field,
 * and saves the new ones (skipping duplicates).
 *
 * Adzuna gives genuine, city-level Canadian listings, so the scraper can answer a real question:
 * "software developer internships in Toronto, ON". The free API keys are read from configuration
 * (adzuna.app-id / adzuna.app-key, or the ADZUNA_APP_ID / ADZUNA_APP_KEY environment variables);
 * with no keys set, the scraper reports that clearly instead of failing.
 *
 * As with any external source, everything that can go wrong is handled here - keys missing, API
 * unreachable, non-200 status, unparseable body, zero results - by logging and returning a
 * {@link ScrapeResult} rather than letting an exception escape.
 */
@Service
public class JobScraperService {

    private static final Logger log = LoggerFactory.getLogger(JobScraperService.class);

    private final ScrapedJobRepository repository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final String appId;
    private final String appKey;
    private final String country;
    private final int resultsPerPage;
    private final String defaultLocation;
    private final String defaultKeywords;

    public JobScraperService(ScrapedJobRepository repository,
                             @Value("${adzuna.app-id:}") String appId,
                             @Value("${adzuna.app-key:}") String appKey,
                             @Value("${adzuna.country:ca}") String country,
                             @Value("${adzuna.results-per-page:20}") int resultsPerPage,
                             @Value("${scraper.default-location:Toronto, ON}") String defaultLocation,
                             @Value("${scraper.default-keywords:software developer intern}") String defaultKeywords) {
        this.repository = repository;
        this.appId = appId;
        this.appKey = appKey;
        this.country = country;
        this.resultsPerPage = resultsPerPage;
        this.defaultLocation = defaultLocation;
        this.defaultKeywords = defaultKeywords;
    }

    /** True only when both Adzuna keys are present, so callers can show setup guidance. */
    public boolean isConfigured() {
        return StringUtils.hasText(appId) && StringUtils.hasText(appKey);
    }

    public String defaultLocation() {
        return defaultLocation;
    }

    public String defaultKeywords() {
        return defaultKeywords;
    }

    /** Scheduler entry point: searches with the configured default location and keywords. */
    public ScrapeResult scrape() {
        return scrape(defaultLocation, defaultKeywords);
    }

    /**
     * Searches Adzuna for {@code keywords} in {@code location}, saving any listings not already
     * stored. Blank arguments fall back to the configured defaults.
     */
    public ScrapeResult scrape(String location, String keywords) {
        String where = StringUtils.hasText(location) ? location.trim() : defaultLocation;
        String what = StringUtils.hasText(keywords) ? keywords.trim() : defaultKeywords;

        if (!isConfigured()) {
            String message = "Adzuna API keys are not set. Add free keys "
                    + "(ADZUNA_APP_ID / ADZUNA_APP_KEY) - see the README.";
            log.warn(message);
            return ScrapeResult.failure(message);
        }

        log.info("Searching Adzuna for '{}' in '{}'", what, where);

        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(buildSearchUri(where, what))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            log.warn("Could not reach the jobs API: {}", e.getMessage());
            return ScrapeResult.failure("Could not reach the jobs API: " + e.getMessage());
        }

        if (response.statusCode() == 401 || response.statusCode() == 403) {
            return ScrapeResult.failure("Adzuna rejected the request - check that your API keys are correct.");
        }
        if (response.statusCode() != 200) {
            log.warn("Adzuna returned HTTP {}", response.statusCode());
            return ScrapeResult.failure("Jobs API returned HTTP " + response.statusCode() + ".");
        }

        JsonNode results;
        try {
            results = objectMapper.readTree(response.body()).path("results");
        } catch (Exception e) {
            log.warn("Could not parse the jobs API response: {}", e.getMessage());
            return ScrapeResult.failure("Could not parse the jobs API response.");
        }

        if (!results.isArray() || results.isEmpty()) {
            return new ScrapeResult(true, 0, 0, 0,
                    String.format("No jobs found for '%s' in '%s'. Try broadening your search.", what, where));
        }

        int found = 0;
        int saved = 0;
        int skipped = 0;
        for (JsonNode node : results) {
            ScrapedJob job = toJob(node);
            if (job == null) {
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
                    // A concurrent run inserted this URL between the check and the save; the unique
                    // constraint did its job, so count it as already-seen and keep going.
                    skipped++;
                }
            }
        }

        String message = String.format("Found %d job(s) for '%s' in '%s': %d new, %d already saved.",
                found, what, where, saved, skipped);
        log.info(message);
        return new ScrapeResult(true, found, saved, skipped, message);
    }

    private URI buildSearchUri(String where, String what) {
        String url = String.format("https://api.adzuna.com/v1/api/jobs/%s/search/1", country)
                + "?app_id=" + enc(appId)
                + "&app_key=" + enc(appKey)
                + "&results_per_page=" + resultsPerPage
                + "&what=" + enc(what)
                + "&where=" + enc(where)
                + "&sort_by=date";
        return URI.create(url);
    }

    private String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private ScrapedJob toJob(JsonNode node) {
        String title = clean(node.path("title").asText(""));
        String company = clean(node.path("company").path("display_name").asText(""));
        String location = node.path("location").path("display_name").asText("");
        String url = node.path("redirect_url").asText("");
        String created = node.path("created").asText("");
        String postedDate = created.length() >= 10 ? created.substring(0, 10) : created;

        if (title.isBlank() || url.isBlank()) {
            return null;
        }
        return new ScrapedJob(title, company, location, postedDate, url);
    }

    /** Adzuna can wrap matched terms in HTML markup; Jsoup strips it back to plain text. */
    private String clean(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return Jsoup.parse(html).text().trim();
    }
}
