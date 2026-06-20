package com.jobtracker.scraper;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Phase 4 - a job listing pulled from an external site by the scraper.
 *
 * The {@code url} column is unique: it is the natural key used to tell whether we have already
 * saved a listing, which is how the scraper skips duplicates on later runs.
 */
@Entity
@Table(name = "scraped_job")
public class ScrapedJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    private String company;

    private String location;

    private String postedDate;

    @Column(nullable = false, unique = true, length = 1000)
    private String url;

    @Column(nullable = false)
    private LocalDateTime scrapedAt;

    protected ScrapedJob() {
    }

    public ScrapedJob(String title, String company, String location, String postedDate, String url) {
        this.title = title;
        this.company = company;
        this.location = location;
        this.postedDate = postedDate;
        this.url = url;
        this.scrapedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCompany() {
        return company;
    }

    public String getLocation() {
        return location;
    }

    public String getPostedDate() {
        return postedDate;
    }

    public String getUrl() {
        return url;
    }

    public LocalDateTime getScrapedAt() {
        return scrapedAt;
    }
}
