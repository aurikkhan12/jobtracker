package com.jobtracker.resume;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Phase 5 - the resume matcher endpoint.
 *
 *   POST /api/resume/match   compare a resume against a job description
 */
@RestController
@RequestMapping("/api/resume")
public class ResumeMatcherController {

    private final ResumeMatcherService matcherService;

    public ResumeMatcherController(ResumeMatcherService matcherService) {
        this.matcherService = matcherService;
    }

    @PostMapping("/match")
    public KeywordMatchResult match(@Valid @RequestBody ResumeMatchRequest request) {
        return matcherService.match(request.jobDescription(), request.resume());
    }
}
