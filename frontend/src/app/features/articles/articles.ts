import { AfterViewInit, Component, DestroyRef, inject, OnInit, signal, ViewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { MatTableDataSource, MatTableModule } from '@angular/material/table';
import { MatPaginator, MatPaginatorModule } from '@angular/material/paginator';
import { MatSort, MatSortModule } from '@angular/material/sort';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatIconModule } from '@angular/material/icon';
import { MatCardModule } from '@angular/material/card';

import { ArticleApi, ArticleListItem } from './article-api';

@Component({
  selector: 'app-articles',
  imports: [
    MatTableModule,
    MatPaginatorModule,
    MatSortModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatCardModule
  ],
  templateUrl: './articles.html',
  styleUrl: './articles.scss'
})
export class Articles implements OnInit, AfterViewInit {
  private readonly articleApi = inject(ArticleApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly client = 12;

  readonly loading = signal(true);
  readonly loadFailed = signal(false);

  displayedColumns: string[] = [
    'id',
    'articleNo',
    'articleType',
    'client',
    'deleted'
  ];

  readonly dataSource = new MatTableDataSource<ArticleListItem>([]);

  @ViewChild(MatPaginator)
  paginator!: MatPaginator;

  @ViewChild(MatSort)
  sort!: MatSort;

  ngOnInit(): void {
    this.articleApi.listArticles(this.client).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: articles => {
        this.dataSource.data = articles;
        this.loading.set(false);
      },
      error: () => {
        this.loadFailed.set(true);
        this.loading.set(false);
      }
    });
  }

  ngAfterViewInit(): void {
    this.dataSource.paginator = this.paginator;
    this.dataSource.sort = this.sort;
  }

  applyFilter(event: Event): void {
    const filterValue = (event.target as HTMLInputElement).value;

    this.dataSource.filter = filterValue.trim().toLowerCase();

    this.dataSource.paginator?.firstPage();
  }

  get totalArticles(): number {
    return this.dataSource.data.length;
  }

  get nonDeletedArticles(): number {
    return this.dataSource.data.filter(article => !article.deleted).length;
  }
}
