package com.jobtracker.model;

/**
 * The lifecycle stages of a job application. Stored in the database as text
 * (see {@code @Enumerated(EnumType.STRING)} on the entity) so the values stay
 * readable in SQL and survive reordering of this enum.
 */
public enum ApplicationStatus {
    SAVED,
    APPLIED,
    INTERVIEWING,
    OFFER,
    REJECTED,
    ACCEPTED
}
