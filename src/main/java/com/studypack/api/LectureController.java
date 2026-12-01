package com.studypack.api;

import com.studypack.api.dto.*;
import com.studypack.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/lectures")
@RequiredArgsConstructor
public class LectureController {

    private final LectureService lectureService;
    private final CurrentUser currentUser;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<LectureUploadResponse> uploadLecture(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title) throws IOException {
        LectureUploadResponse response = lectureService.createFromUpload(file, title, currentUser.getCurrentUserId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping
    public List<LectureListItem> listLectures() {
        return lectureService.getLectures(currentUser.getCurrentUserId());
    }

    @GetMapping("/{id}")
    public LectureDetailResponse getLecture(@PathVariable UUID id) {
        return lectureService.getLectureDetail(id, currentUser.getCurrentUserId());
    }

    @GetMapping("/{id}/transcript")
    public ResponseEntity<?> getTranscript(
            @PathVariable UUID id,
            @RequestParam(value = "format", defaultValue = "json") String format) {
        Object result = lectureService.getTranscript(id, format, currentUser.getCurrentUserId());
        if ("srt".equalsIgnoreCase(format) || "vtt".equalsIgnoreCase(format)) {
            String ext = format.toLowerCase();
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"transcript." + ext + "\"")
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(result.toString());
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/study-pack")
    public StudyPackResponse getStudyPack(@PathVariable UUID id) {
        return lectureService.getStudyPack(id, currentUser.getCurrentUserId());
    }

    @GetMapping("/{id}/media")
    public ResponseEntity<Resource> streamMedia(@PathVariable UUID id) {
        LectureService.MediaResourceInfo info = lectureService.getMediaResource(id, currentUser.getCurrentUserId());
        MediaType mediaType = (info.mimeType() != null && !info.mimeType().isBlank())
                ? MediaType.parseMediaType(info.mimeType())
                : MediaType.APPLICATION_OCTET_STREAM;
        return ResponseEntity.ok()
                .contentType(mediaType)
                .body(info.resource());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLecture(@PathVariable UUID id) {
        lectureService.deleteLecture(id, currentUser.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }
}
