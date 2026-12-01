package com.studypack.job;

import com.studypack.model.Job;
import com.studypack.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.net.InetAddress;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobWorker {

    private final JobRepository jobRepository;
    private final PipelineRunner pipelineRunner;
    private final JobProperties jobProperties;
    private final AtomicInteger activeWorkers = new AtomicInteger(0);

    @Scheduled(fixedDelayString = "${studypack.job.poll-interval-ms:5000}")
    public void pollAndRun() {
        if (activeWorkers.get() >= jobProperties.getMaxConcurrent()) {
            return;
        }

        Optional<Job> claimed = claimNextJob();
        if (claimed.isEmpty()) {
            return;
        }

        Job job = claimed.get();
        activeWorkers.incrementAndGet();
        try {
            pipelineRunner.runPipeline(job);
        } catch (Exception e) {
            log.error("Unhandled worker exception for job {}", job.getId(), e);
        } finally {
            activeWorkers.decrementAndGet();
        }
    }

    @Transactional
    protected Optional<Job> claimNextJob() {
        Optional<Job> opt = jobRepository.findAndLockNextQueuedJob();
        if (opt.isPresent()) {
            Job job = opt.get();
            job.setWorkerId(resolveWorkerId());
            jobRepository.save(job);
        }
        return opt;
    }

    private String resolveWorkerId() {
        try {
            return InetAddress.getLocalHost().getHostName() + "-" + Thread.currentThread().getName();
        } catch (Exception e) {
            return "worker-" + Thread.currentThread().getName();
        }
    }
}
