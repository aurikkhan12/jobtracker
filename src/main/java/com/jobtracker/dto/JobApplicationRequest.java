package com.jobtracker.dto;

import com.jobtracker.model.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Phase 2 - the request body for creating or updating an application.
 *
 * Kept separate from the {@code JobApplication} entity so the API contract and the database model
 * can evolve independently, and so clients can never set server-managed fields like {@code id}.
 * The validation annotations are checked automatically by {@code @Valid} in the controller.
 */
public record JobApplicationRequest(

        @NotBlank(message = "company is required")
        String company,

        @NotBlank(message = "position is required")
        String position,

        @NotNull(message = "status is required (SAVED, APPLIED, INTERVIEWING, OFFER, REJECTED, ACCEPTED)")
        ApplicationStatus status,

        LocalDate deadline,

        String notes,

        String url
) {
}
