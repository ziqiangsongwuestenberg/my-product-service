package com.song.my_pim.web.job;

import com.song.my_pim.dto.job.JobDefinitionItem;
import com.song.my_pim.dto.job.JobHistoryItem;
import com.song.my_pim.entity.job.JobStatus;
import com.song.my_pim.entity.job.JobType;
import com.song.my_pim.repository.job.JobHistoryRepository;
import com.song.my_pim.repository.job.JobRepository;
import com.song.my_pim.service.job.JobQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobController.class)
@Import(JobQueryService.class)
class JobControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean JobRepository jobs;
    @MockitoBean JobHistoryRepository history;

    @Test
    void returnsClientDefinitionsAsDtos() throws Exception {
        when(jobs.findByClientIdOrderByIdAsc(12)).thenReturn(List.of(new JobDefinitionItem(
                7L, "Daily export", JobType.EXPORT_ARTICLES_XML_TO_S3, 12, true,
                "0 */5 * * * *", OffsetDateTime.parse("2026-12-16T08:00:00Z"))));

        mvc.perform(get("/api/jobs").param("client", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clientId").value(12))
                .andExpect(jsonPath("$[0].name").value("Daily export"))
                .andExpect(jsonPath("$[0].paramsJson").doesNotHaveJsonPath());
    }

    @Test
    void returnsFilteredPageWithTotalAndDuration() throws Exception {
        var page = PageRequest.of(1, 2, Sort.by(Sort.Direction.ASC, "startedAt", "id"));
        var started = OffsetDateTime.parse("2026-12-16T08:00:00Z");
        var run = new JobHistoryItem(21L, UUID.randomUUID(), 7L, JobStatus.SUCCESS, started,
                started, started.plusSeconds(2), "s3://example/export.xml", 0L, "abc");
        when(history.findDashboardHistory(12, null, JobStatus.SUCCESS, page))
                .thenReturn(new PageImpl<>(List.of(run, run), page, 27));

        mvc.perform(get("/api/jobs/history").param("client", "12").param("status", "SUCCESS")
                        .param("page", "1").param("size", "2").param("sortBy", "startedAt").param("direction", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(27))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content[0].durationMs").value(2000))
                .andExpect(jsonPath("$.content[0].sizeBytes").value(0))
                .andExpect(jsonPath("$.content[0].artifactUri").value("s3://example/export.xml"));
        verifyNoInteractions(jobs);
    }

    @Test
    void returnsNotFoundForJobOutsideClientScope() throws Exception {
        mvc.perform(get("/api/jobs/history").param("client", "12").param("jobId", "7"))
                .andExpect(status().isNotFound());
        verifyNoInteractions(history);
    }

    @Test
    void rejectsMissingClientAndInvalidHistoryParameters() throws Exception {
        mvc.perform(get("/api/jobs")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/jobs/history").param("client", "12").param("size", "101"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/jobs/history").param("client", "12").param("sortBy", "paramsJson"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/jobs/history").param("client", "12").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(jobs, history);
    }
}
