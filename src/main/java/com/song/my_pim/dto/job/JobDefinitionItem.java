package com.song.my_pim.dto.job;

import com.song.my_pim.entity.job.JobType;

import java.time.OffsetDateTime;

public record JobDefinitionItem(Long id, String name, JobType jobType, Integer clientId, boolean enabled,
                                String cron, OffsetDateTime nextRunAt) {
}
