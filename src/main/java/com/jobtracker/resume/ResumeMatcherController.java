package com.jobtracker.resume;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Phase 5 - the resume matcher endpoints.
 *
 *   POST /api/resume/match     compare a resume against a job description
 *   GET  /api/resume/ai-status whether the optional Claude integration is configured
 */
@RestController
@RequestMapping("/api/resume")
public class ResumeMatcherController {

    private final ResumeMatcherService matcherService;
    private final ClaudeResumeAdvisor claudeAdvisor;

    public ResumeMatcherController(ResumeMatcherService matcherService, ClaudeResumeAdvisor claudeAdvisor) {
        this.matcherService = matcherService;
        this.claudeAdvisor = claudeAdvisor;
    }

    @PostMapping("/match")
    public KeywordMatchResult match(@Valid @RequestBody ResumeMatchRequest request) {
        KeywordMatchResult result = matcherService.match(request.jobDescription(), request.resume());

        if (request.useAi() && claudeAdvisor.isEnabled()) {
            String suggestions = claudeAdvisor.suggest(request.jobDescription(), result.missing());
            return new KeywordMatchResult(
                    result.totalKeywords(),
                    result.matchedCount(),
                    result.matchPercentage(),
                    result.matched(),
                    result.missing(),
                    suggestions);
        }
        return result;
    }

    @GetMapping("/ai-status")
    public Map<String, Boolean> aiStatus() {
        return Map.of("enabled", claudeAdvisor.isEnabled());
    }
}
