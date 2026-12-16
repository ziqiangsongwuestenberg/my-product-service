import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Articles } from './articles';

describe('Articles', () => {
  let component: Articles;
  let fixture: ComponentFixture<Articles>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Articles],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(Articles);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('loads client articles and counts deleted records only in the total', async () => {
    http.expectOne('/api/articles?client=12').flush([
      { id: 1, articleNo: 'A-100101', articleType: 'Article', client: 12, deleted: false },
      { id: 2, articleNo: 'P-1001', articleType: 'Product', client: 12, deleted: true }
    ]);

    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.textContent).toContain('A-100101');
    expect(component.totalArticles).toBe(2);
    expect(component.nonDeletedArticles).toBe(1);

    const search = page.querySelector<HTMLInputElement>('input')!;
    search.value = 'p-1001';
    search.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    expect(page.textContent).toContain('P-1001');
    expect(page.textContent).not.toContain('A-100101');
    expect(component.totalArticles).toBe(2);
  });

  it('shows a loading error when the request fails', async () => {
    http.expectOne('/api/articles?client=12').flush(null, {
      status: 500,
      statusText: 'Internal Server Error'
    });

    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.querySelector('[role="alert"]')?.textContent).toContain('Could not load articles.');
  });
});
