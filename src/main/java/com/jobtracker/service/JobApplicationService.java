package com.jobtracker.service;

import com.jobtracker.dto.JobApplicationRequest;
import com.jobtracker.exception.ResourceNotFoundException;
import com.jobtracker.model.JobApplication;
import com.jobtracker.repository.JobApplicationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Phase 2/3 - the service layer: the business logic between the controller and the repository.
 *
 * The controller deals with HTTP, the repository deals with the database, and this class holds
 * the rules in between (e.g. "updating something that does not exist is a 404"). The repository
 * is supplied through the constructor - that is dependency injection.
 */
@Service
public class JobApplicationService {

    private final JobApplicationRepository repository;

    public JobApplicationService(JobApplicationRepository repository) {
        this.repository = repository;
    }

    public List<JobApplication> findAll() {
        return repository.findAll();
    }

    public JobApplication findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No job application found with id " + id));
    }

    public JobApplication create(JobApplicationRequest request) {
        JobApplication application = new JobApplication(
                request.company(),
                request.position(),
                request.status(),
                request.deadline(),
                request.notes(),
                request.url());
        return repository.save(application);
    }

    public JobApplication update(Long id, JobApplicationRequest request) {
        JobApplication application = findById(id);
        application.setCompany(request.company());
        application.setPosition(request.position());
        application.setStatus(request.status());
        application.setDeadline(request.deadline());
        application.setNotes(request.notes());
        application.setUrl(request.url());
        return repository.save(application);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("No job application found with id " + id);
        }
        repository.deleteById(id);
    }
}
