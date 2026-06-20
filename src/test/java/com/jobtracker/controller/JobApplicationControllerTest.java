package com.jobtracker.controller;

import com.jobtracker.exception.ResourceNotFoundException;
import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.model.JobApplication;
import com.jobtracker.service.JobApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobApplicationController.class)
class JobApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobApplicationService service;

    private JobApplication sample(long id) {
        JobApplication app = new JobApplication("Acme", "Java Developer", ApplicationStatus.APPLIED, null, null, null);
        ReflectionTestUtils.setField(app, "id", id);
        return app;
    }

    @Test
    void getAllReturnsApplications() throws Exception {
        when(service.findAll()).thenReturn(List.of(sample(1L)));

        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].company").value("Acme"))
                .andExpect(jsonPath("$[0].status").value("APPLIED"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(service.create(any())).thenReturn(sample(42L));

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Acme\",\"position\":\"Java Developer\",\"status\":\"APPLIED\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/applications/42"))
                .andExpect(jsonPath("$.id").value(42));
    }

    @Test
    void createWithBlankCompanyReturns400() throws Exception {
        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"\",\"position\":\"Java Developer\",\"status\":\"APPLIED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.company").exists());
    }

    @Test
    void createWithInvalidStatusReturns400() throws Exception {
        // An unknown enum value makes Jackson fail to deserialize the body
        // (HttpMessageNotReadableException) - the GlobalExceptionHandler turns it into a clean 400.
        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Acme\",\"position\":\"Java Developer\",\"status\":\"NOT_A_STATUS\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMissingReturns404() throws Exception {
        when(service.findById(eq(99L)))
                .thenThrow(new ResourceNotFoundException("No job application found with id 99"));

        mockMvc.perform(get("/api/applications/99"))
                .andExpect(status().isNotFound());
    }
}
