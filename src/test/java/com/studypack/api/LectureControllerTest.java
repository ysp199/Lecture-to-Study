package com.studypack.api;

import com.studypack.api.dto.LectureListItem;
import com.studypack.api.dto.LectureUploadResponse;
import com.studypack.api.dto.SegmentDto;
import com.studypack.api.dto.TranscriptResponse;
import com.studypack.security.CurrentUser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LectureController.class)
@AutoConfigureMockMvc(addFilters = false)
class LectureControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LectureService lectureService;

    @MockitoBean
    private CurrentUser currentUser;

    @Test
    @DisplayName("POST /api/lectures returns 202 Accepted on valid upload")
    void uploadReturns202() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID lectureId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();

        when(currentUser.getCurrentUserId()).thenReturn(userId);
        when(lectureService.createFromUpload(any(), any(), eq(userId)))
                .thenReturn(new LectureUploadResponse(lectureId, jobId, "Queued"));

        MockMultipartFile file = new MockMultipartFile("file", "lecture.mp3", "audio/mpeg", "audio".getBytes());

        mockMvc.perform(multipart("/api/lectures").file(file))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.lectureId").value(lectureId.toString()))
                .andExpect(jsonPath("$.jobId").value(jobId.toString()));
    }

    @Test
    @DisplayName("GET /api/lectures returns user's lectures")
    void listLecturesReturnsList() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID lectureId = UUID.randomUUID();
        when(currentUser.getCurrentUserId()).thenReturn(userId);
        when(lectureService.getLectures(userId)).thenReturn(List.of(
                new LectureListItem(lectureId, "Algorithms 101", "UPLOAD", 1800, "COMPLETED", 100, null, Instant.now())
        ));

        mockMvc.perform(get("/api/lectures"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Algorithms 101"));
    }

    @Test
    @DisplayName("GET /api/lectures/{id}/transcript returns JSON segments")
    void getTranscriptJson() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID lectureId = UUID.randomUUID();
        when(currentUser.getCurrentUserId()).thenReturn(userId);
        when(lectureService.getTranscript(lectureId, "json", userId))
                .thenReturn(new TranscriptResponse(lectureId, List.of(new SegmentDto(0, 0, 2000, "Welcome"))));

        mockMvc.perform(get("/api/lectures/{id}/transcript", lectureId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.segments[0].text").value("Welcome"));
    }
}
