package com.studypack.api;

import com.studypack.api.dto.JobStatusResponse;
import com.studypack.job.JobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @GetMapping("/{id}")
    public JobStatusResponse getJobStatus(@PathVariable UUID id) {
        return jobService.getJobStatus(id);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelJob(@PathVariable UUID id) {
        jobService.cancelJob(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<Void> retryJob(@PathVariable UUID id) {
        jobService.retryJob(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/{id}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamJobEvents(@PathVariable UUID id) {
        SseEmitter emitter = new SseEmitter(300_000L);
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();

        var future = executor.scheduleAtFixedRate(() -> {
            try {
                JobStatusResponse status = jobService.getJobStatus(id);
                emitter.send(SseEmitter.event().name("status").data(status));
                if ("COMPLETED".equals(status.state())
                        || "FAILED".equals(status.state())
                        || "CANCELLED".equals(status.state())) {
                    emitter.complete();
                    executor.shutdown();
                }
            } catch (Exception e) {
                emitter.completeWithError(e);
                executor.shutdown();
            }
        }, 0, 2, TimeUnit.SECONDS);

        emitter.onCompletion(() -> {
            future.cancel(true);
            executor.shutdown();
        });
        emitter.onTimeout(() -> {
            future.cancel(true);
            executor.shutdown();
        });

        return emitter;
    }
}
