package com.jobtracker.resume;

import java.util.List;

/**
 * Phase 5 - the result of comparing a resume against a job description.
 *
 * @param totalKeywords  distinct keywords extracted from the job description
 * @param matchedCount   how many of those appear in the resume
 * @param matchPercentage matched / total, as a percentage rounded to one decimal
 * @param matched        keywords present in both (good - already covered)
 * @param missing        keywords in the posting but not the resume (the gaps to address)
 * @param aiSuggestions  optional advice from the Claude API; null when AI is off or unavailable
 */
public record KeywordMatchResult(
        int totalKeywords,
        int matchedCount,
        double matchPercentage,
        List<String> matched,
        List<String> missing,
        String aiSuggestions
) {
}
