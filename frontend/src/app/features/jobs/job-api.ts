import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

export interface JobDefinition {
  id: number;
  name: string;
  jobType: string;
  clientId: number;
  enabled: boolean;
  cron: string;
  nextRunAt: string;
}

export type JobStatus = 'RUNNING' | 'SUCCESS' | 'FAILED' | 'SKIPPED';
export type HistorySortField = 'scheduledTime' | 'startedAt' | 'finishedAt';

export interface JobRun {
  id: number;
  runUid: string;
  jobId: number;
  status: JobStatus;
  scheduledTime: string;
  startedAt: string | null;
  finishedAt: string | null;
  durationMs: number | null;
  artifactUri: string | null;
  sizeBytes: number | null;
  checksumSha256: string | null;
}

export interface JobHistoryPage {
  content: JobRun[];
  page: number;
  size: number;
  totalElements: number;
}

export interface JobHistoryQuery {
  page: number;
  size: number;
  status: JobStatus | '';
  sortBy: HistorySortField;
  direction: 'ASC' | 'DESC';
}

@Injectable({ providedIn: 'root' })
export class JobApi {
  private readonly http = inject(HttpClient);

  listDefinitions(client: number) {
    return this.http.get<JobDefinition[]>('/api/jobs', { params: { client } });
  }

  listHistory(client: number, query: JobHistoryQuery) {
    const { status, ...pageOptions } = query;
    return this.http.get<JobHistoryPage>('/api/jobs/history', {
      params: { client, ...pageOptions, ...(status ? { status } : {}) }
    });
  }
}
