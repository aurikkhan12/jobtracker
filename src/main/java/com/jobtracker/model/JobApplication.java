package com.jobtracker.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Phase 3 - the JPA entity. Each instance maps to one row in the {@code job_application} table.
 *
 * Hibernate reads these annotations to create the table and translate objects to and from rows,
 * which is exactly the by-hand work the Phase 1 console app did with an ArrayList.
 */
@Entity
@Table(name = "job_application")
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String company;

    @Column(nullable = false)
    private String position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ApplicationStatus status;

    private LocalDate deadline;

    @Column(length = 2000)
    private String notes;

    private String url;

    /** Required by JPA; not for application code to call. */
    protected JobApplication() {
    }

    public JobApplication(String company, String position, ApplicationStatus status,
                          LocalDate deadline, String notes, String url) {
        this.company = company;
        this.position = position;
        this.status = status;
        this.deadline = deadline;
        this.notes = notes;
        this.url = url;
    }

    public Long getId() {
        return id;
    }

    public String getCompany() {
        return company;
    }

    public String getPosition() {
        return position;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public String getNotes() {
        return notes;
    }

    public String getUrl() {
        return url;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
