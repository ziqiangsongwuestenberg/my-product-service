import { Routes } from '@angular/router';
import { Articles } from './features/articles/articles';

export const routes: Routes = [
  { path: '', redirectTo: 'articles', pathMatch: 'full' },
  { path: 'articles', component: Articles },
  { path: 'jobs', loadComponent: () => import('./features/jobs/jobs').then(module => module.Jobs) },
  { path: '**', redirectTo: 'articles' }
];
