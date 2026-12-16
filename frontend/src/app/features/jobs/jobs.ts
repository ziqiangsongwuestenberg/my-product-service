import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, effect, inject, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatSort, MatSortModule, Sort } from '@angular/material/sort';
import { MatTableDataSource, MatTableModule } from '@angular/material/table';
import { MatTabsModule } from '@angular/material/tabs';
import { BehaviorSubject, catchError, map, Observable, of, startWith, switchMap } from 'rxjs';
import { HistorySortField, JobApi, JobDefinition, JobHistoryQuery, JobStatus } from './job-api';

interface LoadState<T> {
  data: T | null;
  loading: boolean;
  failed: boolean;
}

function load<T>(request: Observable<T>): Observable<LoadState<T>> {
  return request.pipe(
    map(data => ({ data, loading: false, failed: false })),
    catchError(() => of({ data: null, loading: false, failed: true })),
    startWith({ data: null, loading: true, failed: false })
  );
}

@Component({
  imports: [
    DatePipe, DecimalPipe, MatButtonModule, MatCardModule, MatFormFieldModule, MatIconModule,
    MatPaginatorModule, MatSelectModule, MatSortModule, MatTableModule, MatTabsModule
  ],
  selector: 'app-jobs',
  styleUrl: './jobs.scss',
  templateUrl: './jobs.html',
})
export class Jobs {
  private readonly api = inject(JobApi);
  private readonly client = 12;
  private readonly refreshDefinitions = new BehaviorSubject<void>(undefined);
  private readonly definitionSort = viewChild<MatSort>('definitionSort');
  private readonly historyQuery = new BehaviorSubject<JobHistoryQuery>({
    page: 0, size: 10, status: '', sortBy: 'scheduledTime', direction: 'DESC'
  });

  readonly definitions = toSignal(this.refreshDefinitions.pipe(
    switchMap(() => load(this.api.listDefinitions(this.client)))
  ), { requireSync: true });

  readonly history = toSignal(this.historyQuery.pipe(
    switchMap(query => load(this.api.listHistory(this.client, query)))
  ), { requireSync: true });

  readonly definitionRows = new MatTableDataSource<JobDefinition>();
  readonly definitionColumns = ['id', 'name', 'jobType', 'clientId', 'enabled', 'cron', 'nextRunAt'];
  readonly historyColumns = [
    'id', 'jobId', 'status', 'scheduledTime', 'startedAt', 'finishedAt',
    'durationMs', 'artifactUri', 'sizeBytes', 'checksumSha256'
  ];
  readonly statuses: JobStatus[] = ['SUCCESS', 'RUNNING', 'FAILED', 'SKIPPED'];
  readonly timeColumns: { field: HistorySortField; label: string }[] = [
    { field: 'scheduledTime', label: 'Scheduled Time' },
    { field: 'startedAt', label: 'Started At' },
    { field: 'finishedAt', label: 'Finished At' }
  ];

  constructor() {
    const defaultAccessor = this.definitionRows.sortingDataAccessor;
    this.definitionRows.sortingDataAccessor = (job, column) =>
      column === 'nextRunAt' ? Date.parse(job.nextRunAt) : defaultAccessor(job, column);
    effect(() => {
      this.definitionRows.sort = this.definitionSort() ?? null;
    });
    effect(() => {
      this.definitionRows.data = this.definitions().data ?? [];
    });
  }

  get query(): JobHistoryQuery {
    return this.historyQuery.value;
  }

  refresh(): void {
    this.refreshDefinitions.next();
    this.historyQuery.next({ ...this.query, page: 0 });
  }

  filterHistory(status: JobStatus | ''): void {
    this.historyQuery.next({ ...this.query, page: 0, status });
  }

  sortHistory(sort: Sort): void {
    this.historyQuery.next({
      ...this.query, page: 0, sortBy: sort.active as HistorySortField,
      direction: sort.direction === 'asc' ? 'ASC' : 'DESC'
    });
  }

  changeHistoryPage(event: PageEvent): void {
    this.historyQuery.next({ ...this.query, page: event.pageIndex, size: event.pageSize });
  }
}
