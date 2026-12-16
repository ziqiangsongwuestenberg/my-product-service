package com.song.my_pim.it;

import com.song.my_pim.dto.job.JobDefinitionItem;
import com.song.my_pim.dto.job.JobHistoryItem;
import com.song.my_pim.entity.job.JobStatus;
import com.song.my_pim.repository.job.JobHistoryRepository;
import com.song.my_pim.repository.job.JobRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class JobDashboardRepositoryIT extends AbstractPostgresIT {
    @Autowired JobRepository jobs;
    @Autowired JobHistoryRepository history;
    @Autowired JdbcTemplate jdbc;

    @Test
    void scopesDefinitionsAndPagedHistoryToClientAndFiltersByStatusAndJob() {
        long seedJob = jobs.findByClientIdOrderByIdAsc(12).getFirst().id();
        long clientJob = jdbc.queryForObject("""
                insert into job (name, job_type, enabled, client_id, cron, next_run_at,
                                 creation_time, update_time, creation_user, update_user)
                values ('Client 13 job', 'EXPORT_ARTICLES_XML_TO_S3', false, 13, '0 */5 * * * *', now(),
                        now(), now(), 'test', 'test')
                returning id
                """, Long.class);
        assertThat(jobs.findByClientIdOrderByIdAsc(13)).extracting(JobDefinitionItem::id).containsExactly(clientJob);
        assertThat(jobs.existsByIdAndClientId(seedJob, 13)).isFalse();

        long first = insertRun(clientJob, JobStatus.SUCCESS);
        insertRun(clientJob, JobStatus.FAILED);
        long latest = insertRun(clientJob, JobStatus.SUCCESS);
        insertRun(seedJob, JobStatus.SUCCESS);

        var order = Sort.by(Sort.Direction.DESC, "scheduledTime", "id");
        var firstPage = history.findDashboardHistory(13, null, JobStatus.SUCCESS, PageRequest.of(0, 1, order));
        assertThat(firstPage.getTotalElements()).isEqualTo(2);
        assertThat(firstPage.getContent()).extracting(JobHistoryItem::id).containsExactly(latest);
        assertThat(firstPage.getContent().getFirst().getDurationMs()).isNull();

        var secondPage = history.findDashboardHistory(13, clientJob, JobStatus.SUCCESS, PageRequest.of(1, 1, order));
        assertThat(secondPage.getContent()).extracting(JobHistoryItem::id).containsExactly(first);
        assertThat(history.findDashboardHistory(13, clientJob, null, PageRequest.of(0, 2, order)).getTotalElements())
                .isEqualTo(3);
        assertThat(history.findDashboardHistory(13, clientJob, JobStatus.SKIPPED, PageRequest.of(0, 10, order)))
                .isEmpty();
    }

    private long insertRun(long jobId, JobStatus status) {
        return jdbc.queryForObject("""
                insert into job_history (job_id, status, scheduled_time, creation_time, update_time,
                                         creation_user, update_user)
                values (?, ?, '2026-12-16 08:00:00+00', now(), now(), 'test', 'test')
                returning id
                """, Long.class, jobId, status.name());
    }
}
