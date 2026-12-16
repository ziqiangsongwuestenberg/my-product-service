import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { MatPaginatorHarness } from '@angular/material/paginator/testing';
import { MatSelectHarness } from '@angular/material/select/testing';
import { MatSortHarness } from '@angular/material/sort/testing';
import { MatTabGroupHarness } from '@angular/material/tabs/testing';
import { MAT_TABS_CONFIG } from '@angular/material/tabs';
import { JobRun } from './job-api';
import { Jobs } from './jobs';

describe('Jobs', () => {
  let fixture: ComponentFixture<Jobs>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Jobs],
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        { provide: MAT_TABS_CONFIG, useValue: { animationDuration: '0ms' } }
      ],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Jobs);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  function expectHistory(expected: Record<string, string> = {}) {
    const request = http.expectOne(req => req.method === 'GET' && req.url === '/api/jobs/history');
    const params = request.request.params;
    for (const [key, value] of Object.entries({
      client: '12', page: '0', size: '10', sortBy: 'scheduledTime', direction: 'DESC', ...expected
    })) {
      expect(params.get(key)).toBe(value);
    }
    expect(params.get('status')).toBe(expected['status'] ?? null);
    return request;
  }

  it('renders definitions and uses server totals, paging, status filtering and time sorting', async () => {
    http.expectOne('/api/jobs?client=12').flush([{
      id: 7, name: 'Daily export', jobType: 'EXPORT_ARTICLES_XML_TO_S3', clientId: 12,
      enabled: true, cron: '0 */5 * * * *', nextRunAt: '2026-12-16T00:00:00Z'
    }]);
    const run: JobRun = {
      id: 31, runUid: 'fecc7767-06c9-4edd-b109-69a7cdd423ab', jobId: 7, status: 'SUCCESS',
      scheduledTime: '2026-12-16T00:00:00Z', startedAt: null, finishedAt: null, durationMs: null,
      artifactUri: 's3://example/export.xml', sizeBytes: 0, checksumSha256: null
    };
    expectHistory().flush({ content: [run], page: 0, size: 10, totalElements: 27 });
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.textContent).toContain('Daily export');
    expect(page.querySelectorAll('.summary-value')[1].textContent?.trim()).toBe('27');

    const loader = TestbedHarnessEnvironment.loader(fixture);
    const tabs = await loader.getHarness(MatTabGroupHarness);
    await tabs.selectTab({ label: 'Job History' });
    await fixture.whenStable();
    expect(page.querySelector('.status.success')?.textContent).toContain('SUCCESS');
    expect(page.textContent).toContain(run.artifactUri);

    const paginator = await loader.getHarness(MatPaginatorHarness);
    await paginator.goToNextPage();
    expectHistory({ page: '1' }).flush({ content: [run], page: 1, size: 10, totalElements: 27 });

    const select = await loader.getHarness(MatSelectHarness);
    await select.clickOptions({ text: 'FAILED' });
    expectHistory({ status: 'FAILED' }).flush({ content: [], page: 0, size: 10, totalElements: 0 });

    const sort = await loader.getHarness(MatSortHarness);
    const [startedAt] = await sort.getSortHeaders({ label: 'Started At' });
    await startedAt.click();
    expectHistory({ status: 'FAILED', sortBy: 'startedAt' }).flush({
      content: [], page: 0, size: 10, totalElements: 0
    });
    await fixture.whenStable();
    expect(page.textContent).toContain('No job runs found.');
  });

  it('renders errors and refreshes both datasets', async () => {
    const failure = { status: 500, statusText: 'Internal Server Error' };
    http.expectOne('/api/jobs?client=12').flush(null, failure);
    expectHistory().flush(null, failure);
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.querySelector('[role="alert"]')?.textContent).toContain('Could not load job definitions');

    page.querySelector<HTMLButtonElement>('.page-header button')!.click();
    http.expectOne('/api/jobs?client=12').flush([]);
    expectHistory().flush({ content: [], page: 0, size: 10, totalElements: 0 });
    await fixture.whenStable();
    expect(page.textContent).toContain('No job definitions found.');
  });
});
