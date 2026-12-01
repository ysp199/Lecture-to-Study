package com.studypack.api;

import com.studypack.api.dto.JobStatusResponse;
import com.studypack.api.dto.JobStepDetail;
import com.studypack.job.JobService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobController.class)
@AutoConfigureMockMvc(addFilters = false)
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobService jobService;

    @Test
    @DisplayName("GET /api/jobs/{id} returns job status")
    void getJobStatus() throws Exception {
        UUID jobId = UUID.randomUUID();
        UUID lectureId = UUID.randomUUID();
        when(jobService.getJobStatus(jobId)).thenReturn(new JobStatusResponse(
                jobId, lectureId, "TRANSCRIBING", "TRANSCRIBING", 45,
                null, null, Instant.now(), null,
                List.of(new JobStepDetail("PREPROCESSING", "COMPLETED", 1, Instant.now(), Instant.now()))
        ));

        mockMvc.perform(get("/api/jobs/{id}", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("TRANSCRIBING"))
                .andExpect(jsonPath("$.progressPct").value(45));
    }

    @Test
    @DisplayName("POST /api/jobs/{id}/cancel delegates to JobService")
    void cancelJob() throws Exception {
        UUID jobId = UUID.randomUUID();
        mockMvc.perform(post("/api/jobs/{id}/cancel", jobId))
                .andExpect(status().isOk());
        verify(jobService).cancelJob(jobId);
    }

    @Test
    @DisplayName("POST /api/jobs/{id}/retry delegates to JobService")
    void retryJob() throws Exception {
        UUID jobId = UUID.randomUUID();
        mockMvc.perform(post("/api/jobs/{id}/retry", jobId))
                .andExpect(status().isOk());
        verify(jobService).retryJob(jobId);
    }
}
