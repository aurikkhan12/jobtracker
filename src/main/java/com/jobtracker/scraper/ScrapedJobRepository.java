package com.jobtracker.scraper;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScrapedJobRepository extends JpaRepository<ScrapedJob, Long> {

    /** Used by the scraper to skip listings it has already saved. */
    boolean existsByUrl(String url);

    /** Newest first, for displaying in the UI. */
    List<ScrapedJob> findAllByOrderByScrapedAtDesc();
}
