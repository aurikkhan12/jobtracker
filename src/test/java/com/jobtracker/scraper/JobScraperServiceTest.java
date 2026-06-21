package com.jobtracker.scraper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class JobScraperServiceTest {

    @Mock
    private ScrapedJobRepository repository;

    private JobScraperService service(String appId, String appKey) {
        return new JobScraperService(repository, appId, appKey, "ca", 20,
                "Toronto, ON", "software developer intern");
    }

    @Test
    void isConfiguredRequiresBothKeys() {
        assertThat(service("", "").isConfigured()).isFalse();
        assertThat(service("id", "").isConfigured()).isFalse();
        assertThat(service("", "key").isConfigured()).isFalse();
        assertThat(service("id", "key").isConfigured()).isTrue();
    }

    @Test
    void scrapeWithoutKeysReportsFailureAndTouchesNothing() {
        ScrapeResult result = service("", "").scrape();

        assertThat(result.success()).isFalse();
        assertThat(result.message()).containsIgnoringCase("Adzuna");
        verifyNoInteractions(repository);
    }
}
