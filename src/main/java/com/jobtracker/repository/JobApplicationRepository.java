package com.jobtracker.repository;

import com.jobtracker.model.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Phase 3 - the repository layer.
 *
 * Extending {@link JpaRepository} gives findAll / findById / save / deleteById / existsById and
 * more for free. This single interface (no implementation needed) replaces all the hand-written
 * list manipulation from the Phase 1 console app.
 */
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
}
