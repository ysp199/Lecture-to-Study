package com.studypack.media;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaProcessor {

    private final MediaProperties mediaProperties;

    public record AudioChunkInfo(Path file, double startSec, double endSec) {}

    public Path extractAudio(Path inputFile) throws IOException, InterruptedException {
        Path outputFile = Files.createTempFile("studypack-audio-", ".wav");
        List<String> args = List.of(
                "-y",
                "-i", inputFile.toAbsolutePath().toString(),
                "-vn",
                "-acodec", "pcm_s16le",
                "-ar", "16000",
                "-ac", "1",
                outputFile.toAbsolutePath().toString()
        );

        FFmpegRunner.ProcessResult result = FFmpegRunner.run(mediaProperties.getFfmpegPath(), args);
        if (result.exitCode() != 0) {
            Files.deleteIfExists(outputFile);
            throw new IOException("FFmpeg audio extraction failed: " + result.stderr());
        }
        log.info("Extracted 16kHz mono WAV to {}", outputFile);
        return outputFile;
    }

    public int getAudioDuration(Path audioFile) throws IOException, InterruptedException {
        List<String> args = List.of(
                "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=noprint_wrappers=1:nokey=1",
                audioFile.toAbsolutePath().toString()
        );

        FFmpegRunner.ProcessResult result = FFmpegRunner.run(mediaProperties.getFfprobePath(), args);
        if (result.exitCode() != 0) {
            throw new IOException("ffprobe failed: " + result.stderr());
        }
        return parseDurationSeconds(result.stdout());
    }

    public int parseDurationSeconds(String rawOutput) {
        if (rawOutput == null || rawOutput.isBlank()) {
            return 0;
        }
        double seconds = Double.parseDouble(rawOutput.trim());
        return (int) Math.ceil(seconds);
    }

    public List<AudioChunkInfo> chunkAudio(Path audioFile, int chunkDurationSec, int overlapSec)
            throws IOException, InterruptedException {
        int totalDuration = getAudioDuration(audioFile);
        if (totalDuration <= 0) {
            throw new IOException("Audio file has zero or invalid duration: " + audioFile);
        }

        List<AudioChunkInfo> chunks = new ArrayList<>();
        if (totalDuration <= chunkDurationSec) {
            Path singleChunk = Files.createTempFile("studypack-chunk-0-", ".wav");
            Files.copy(audioFile, singleChunk, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            chunks.add(new AudioChunkInfo(singleChunk, 0.0, totalDuration));
            return chunks;
        }

        int index = 0;
        double start = 0.0;
        while (start < totalDuration) {
            double end = Math.min(start + chunkDurationSec, totalDuration);
            Path chunkFile = Files.createTempFile("studypack-chunk-" + index + "-", ".wav");

            List<String> args = List.of(
                    "-y",
                    "-ss", String.valueOf(start),
                    "-t", String.valueOf(end - start),
                    "-i", audioFile.toAbsolutePath().toString(),
                    "-acodec", "pcm_s16le",
                    "-ar", "16000",
                    "-ac", "1",
                    chunkFile.toAbsolutePath().toString()
            );

            FFmpegRunner.ProcessResult result = FFmpegRunner.run(mediaProperties.getFfmpegPath(), args);
            if (result.exitCode() != 0) {
                Files.deleteIfExists(chunkFile);
                throw new IOException("FFmpeg chunking failed at chunk " + index + ": " + result.stderr());
            }

            chunks.add(new AudioChunkInfo(chunkFile, start, end));
            if (end >= totalDuration) {
                break;
            }
            start = Math.max(0.0, end - overlapSec);
            index++;
        }

        log.info("Split {}s audio into {} chunks", totalDuration, chunks.size());
        return chunks;
    }
}
