import { Routes } from '@angular/router';

/**
 * Root routes. Feature modules are lazy-loaded here as they land in later phases
 * (auth, dashboard, procurement, payments, ...). Phase 0 ships only the landing.
 */
export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./features/landing/landing').then((m) => m.Landing),
  },
  { path: '**', redirectTo: '' },
];
