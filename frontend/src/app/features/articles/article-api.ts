import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

export interface ArticleListItem {
  id: number;
  articleNo: string;
  articleType: string;
  client: number;
  deleted: boolean;
}

@Injectable({ providedIn: 'root' })
export class ArticleApi {
  private readonly http = inject(HttpClient);

  listArticles(client: number) {
    return this.http.get<ArticleListItem[]>('/api/articles', { params: { client } });
  }
}
