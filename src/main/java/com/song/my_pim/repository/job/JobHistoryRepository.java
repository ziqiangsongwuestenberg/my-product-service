package com.song.my_pim.repository.job;

import com.song.my_pim.entity.job.JobHistoryEntity;
import com.song.my_pim.dto.job.JobHistoryItem;
import com.song.my_pim.entity.job.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobHistoryRepository
        extends JpaRepository<JobHistoryEntity, Long> {

    List<JobHistoryEntity> findTop20ByJob_IdOrderByCreationTimeDesc(Long jobId);

    Optional<JobHistoryEntity> findByRunUid(UUID runUid);

    String DASHBOARD_SCOPE = """
            from JobHistoryEntity h join h.job j
            where j.clientId = :client
              and j.id = coalesce(:jobId, j.id)
              and h.status = coalesce(:status, h.status)
            """;

    @Query(value = """
            select new com.song.my_pim.dto.job.JobHistoryItem(
                h.id, h.runUid, j.id, h.status, h.scheduledTime, h.startedAt, h.finishedAt,
                h.artifactUri, h.sizeBytes, h.checksumSha256)
            """ + DASHBOARD_SCOPE, countQuery = "select count(h) " + DASHBOARD_SCOPE)
    Page<JobHistoryItem> findDashboardHistory(@Param("client") Integer client, @Param("jobId") Long jobId,
                                              @Param("status") JobStatus status, Pageable pageable);
}
