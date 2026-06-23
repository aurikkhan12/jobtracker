package com.jobtracker.resume;

import jakarta.validation.constraints.NotBlank;

/**
 * Phase 5 - request body for the resume matcher.
 *
 * @param jobDescription the full text of the job posting
 * @param resume         the full text of the user's resume
 */
public record ResumeMatchRequest(

        @NotBlank(message = "jobDescription is required")
        String jobDescription,

        @NotBlank(message = "resume is required")
        String resume
) {
}
