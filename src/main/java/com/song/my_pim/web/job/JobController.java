package com.song.my_pim.web.job;

import com.song.my_pim.dto.job.JobDefinitionItem;
import com.song.my_pim.dto.job.JobHistoryPage;
import com.song.my_pim.entity.job.JobStatus;
import com.song.my_pim.service.job.JobQueryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {
    private final JobQueryService jobQueryService;

    @GetMapping
    public List<JobDefinitionItem> listDefinitions(@RequestParam("client") Integer client) {
        return jobQueryService.listDefinitions(client);
    }

    @GetMapping("/history")
    public ResponseEntity<JobHistoryPage> listHistory(
            @RequestParam("client") Integer client,
            @RequestParam(value = "jobId", required = false) Long jobId,
            @RequestParam(value = "status", required = false) JobStatus status,
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(value = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(value = "sortBy", defaultValue = "scheduledTime") HistorySort sortBy,
            @RequestParam(value = "direction", defaultValue = "DESC") Sort.Direction direction) {
        // JPA pagination accepts a signed integer offset.
        if ((long) page * size > Integer.MAX_VALUE) {
            return ResponseEntity.badRequest().build();
        }

        var pageable = PageRequest.of(page, size, Sort.by(direction, sortBy.name(), "id"));
        return ResponseEntity.of(jobQueryService.listHistory(client, jobId, status, pageable));
    }

    public enum HistorySort {
        scheduledTime, startedAt, finishedAt
    }
}
