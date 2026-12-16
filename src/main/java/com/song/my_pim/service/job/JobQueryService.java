package com.song.my_pim.service.job;

import com.song.my_pim.dto.job.JobDefinitionItem;
import com.song.my_pim.dto.job.JobHistoryPage;
import com.song.my_pim.entity.job.JobStatus;
import com.song.my_pim.repository.job.JobHistoryRepository;
import com.song.my_pim.repository.job.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JobQueryService {
    private final JobRepository jobRepository;
    private final JobHistoryRepository historyRepository;

    public List<JobDefinitionItem> listDefinitions(Integer client) {
        return jobRepository.findByClientIdOrderByIdAsc(client);
    }

    public Optional<JobHistoryPage> listHistory(Integer client, Long jobId, JobStatus status, Pageable pageable) {
        if (jobId != null && !jobRepository.existsByIdAndClientId(jobId, client)) {
            return Optional.empty();
        }

        var result = historyRepository.findDashboardHistory(client, jobId, status, pageable);
        return Optional.of(new JobHistoryPage(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements()));
    }
}
