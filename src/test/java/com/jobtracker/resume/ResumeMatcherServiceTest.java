package com.jobtracker.resume;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResumeMatcherServiceTest {

    private final ResumeMatcherService service = new ResumeMatcherService();

    @Test
    void identifiesMissingAndMatchedKeywords() {
        String job = "We need a Java developer with Spring Boot, SQL and Docker experience.";
        String resume = "Experienced Java developer skilled in Spring Boot and SQL.";

        KeywordMatchResult result = service.match(job, resume);

        assertThat(result.matched()).contains("java", "developer", "spring", "boot", "sql");
        assertThat(result.missing()).contains("docker");
        assertThat(result.matchPercentage()).isGreaterThan(0.0);
        assertThat(result.aiSuggestions()).isNull();
    }

    @Test
    void emptyJobDescriptionYieldsZeroKeywords() {
        KeywordMatchResult result = service.match("", "anything");

        assertThat(result.totalKeywords()).isZero();
        assertThat(result.matchPercentage()).isZero();
    }

    @Test
    void commonStopWordsAreNotKeywords() {
        KeywordMatchResult result = service.match("the and for with you our this that", "empty resume");

        assertThat(result.totalKeywords()).isZero();
    }
}
