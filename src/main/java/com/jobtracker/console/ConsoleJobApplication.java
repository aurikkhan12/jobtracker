package com.jobtracker.console;

import java.time.LocalDate;

/**
 * Phase 1 - a plain Java object (POJO) with no frameworks.
 *
 * This is the in-memory model used by {@link ConsoleApp}. The Spring Boot side of the
 * project later uses its own JPA entity ({@code com.jobtracker.model.JobApplication});
 * keeping this class framework-free shows the "before" of what Spring automates.
 */
public class ConsoleJobApplication {

    private final int id;
    private String company;
    private String position;
    private String status;
    private LocalDate deadline;
    private String notes;

    public ConsoleJobApplication(int id, String company, String position, String status,
                                 LocalDate deadline, String notes) {
        this.id = id;
        this.company = company;
        this.position = position;
        this.status = status;
        this.deadline = deadline;
        this.notes = notes;
    }

    public int getId() {
        return id;
    }

    public String getCompany() {
        return company;
    }

    public String getPosition() {
        return position;
    }

    public String getStatus() {
        return status;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public String getNotes() {
        return notes;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public String toString() {
        return String.format("#%-3d | %-22s | %-22s | %-12s | deadline: %-10s | %s",
                id,
                company,
                position,
                status,
                deadline == null ? "-" : deadline,
                notes == null ? "" : notes);
    }
}
