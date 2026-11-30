package com.studypack.media;

import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
public final class FFmpegRunner {

    private static final long DEFAULT_TIMEOUT_MINUTES = 30;

    private FFmpegRunner() {}

    public record ProcessResult(int exitCode, String stdout, String stderr) {}

    public static ProcessResult run(String executablePath, List<String> args) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(executablePath);
        command.addAll(args);

        log.debug("Executing command: {}", String.join(" ", command));

        ProcessBuilder pb = new ProcessBuilder(command);
        Process process = pb.start();

        StringBuilder stdout = new StringBuilder();
        StringBuilder stderr = new StringBuilder();

        Thread outThread = Thread.ofVirtual().start(() -> readStream(process.getInputStream(), stdout));
        Thread errThread = Thread.ofVirtual().start(() -> readStream(process.getErrorStream(), stderr));

        boolean finished = process.waitFor(DEFAULT_TIMEOUT_MINUTES, TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
            throw new IOException("Process timed out after " + DEFAULT_TIMEOUT_MINUTES + " minutes: " + executablePath);
        }

        outThread.join(5000);
        errThread.join(5000);

        int exitCode = process.exitValue();
        if (exitCode != 0) {
            log.warn("Command exited with code {}: {}", exitCode, stderr);
        }
        return new ProcessResult(exitCode, stdout.toString(), stderr.toString());
    }

    private static void readStream(java.io.InputStream stream, StringBuilder target) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                target.append(line).append('\n');
            }
        } catch (IOException e) {
            log.debug("Stream read interrupted: {}", e.getMessage());
        }
    }
}
