package com.jobtracker.service;

import com.jobtracker.dto.JobApplicationRequest;
import com.jobtracker.exception.ResourceNotFoundException;
import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.model.JobApplication;
import com.jobtracker.repository.JobApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

    @Mock
    private JobApplicationRepository repository;

    @InjectMocks
    private JobApplicationService service;

    @Test
    void createSavesAndReturnsApplication() {
        JobApplicationRequest request = new JobApplicationRequest(
                "Acme", "Java Developer", ApplicationStatus.APPLIED, null, "notes", null);
        when(repository.save(any(JobApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobApplication created = service.create(request);

        assertThat(created.getCompany()).isEqualTo("Acme");
        assertThat(created.getPosition()).isEqualTo("Java Developer");
        assertThat(created.getStatus()).isEqualTo(ApplicationStatus.APPLIED);
        verify(repository).save(any(JobApplication.class));
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void deleteThrowsAndDoesNotDeleteWhenMissing() {
        when(repository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).deleteById(any());
    }

    @Test
    void findAllDelegatesToRepository() {
        when(repository.findAll()).thenReturn(List.of(
                new JobApplication("Acme", "Dev", ApplicationStatus.APPLIED, null, null, null)));

        assertThat(service.findAll()).hasSize(1);
    }
}
