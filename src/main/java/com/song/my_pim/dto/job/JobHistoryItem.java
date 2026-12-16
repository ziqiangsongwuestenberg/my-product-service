package com.song.my_pim.dto.job;

import com.song.my_pim.entity.job.JobStatus;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

public record JobHistoryItem(Long id, UUID runUid, Long jobId, JobStatus status, OffsetDateTime scheduledTime,
                             OffsetDateTime startedAt, OffsetDateTime finishedAt, String artifactUri,
                             Long sizeBytes, String checksumSha256) {
    public Long getDurationMs() {
        return startedAt == null || finishedAt == null ? null : Duration.between(startedAt, finishedAt).toMillis();
    }
}
