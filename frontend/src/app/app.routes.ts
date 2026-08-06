import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';

/**
 * Root routes.
 *  - '' public landing
 *  - '/login' public login page
 *  - '/app' authenticated shell (protected by authGuard) with lazy feature children
 */
export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/landing/landing').then((m) => m.Landing),
  },
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: 'register',
    loadComponent: () => import('./features/auth/register/register').then((m) => m.Register),
  },
  {
    path: 'app',
    canActivate: [authGuard],
    loadComponent: () => import('./core/layout/shell/shell').then((m) => m.Shell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
      },
      {
        path: 'organization',
        loadComponent: () =>
          import('./features/organization/organization-page').then((m) => m.OrganizationPage),
      },
      {
        path: 'vendors',
        loadComponent: () => import('./features/vendors/vendors-page').then((m) => m.VendorsPage),
      },
      {
        path: 'catalog',
        loadComponent: () => import('./features/catalog/catalog-page').then((m) => m.CatalogPage),
      },
      {
        path: 'purchase-requests',
        loadComponent: () =>
          import('./features/procurement/purchase-requests-page').then((m) => m.PurchaseRequestsPage),
      },
      {
        path: 'purchase-requests/:id',
        loadComponent: () =>
          import('./features/procurement/purchase-request-detail-page').then((m) => m.PurchaseRequestDetailPage),
      },
      {
        path: 'rfqs',
        loadComponent: () => import('./features/rfq/rfq-list-page').then((m) => m.RfqListPage),
      },
      {
        path: 'rfqs/:id',
        loadComponent: () => import('./features/rfq/rfq-detail-page').then((m) => m.RfqDetailPage),
      },
      {
        path: 'purchase-orders',
        loadComponent: () => import('./features/orders/po-list-page').then((m) => m.PoListPage),
      },
      {
        path: 'purchase-orders/:id',
        loadComponent: () => import('./features/orders/po-detail-page').then((m) => m.PoDetailPage),
      },
      {
        path: 'payments',
        loadComponent: () => import('./features/payments/payments-list-page').then((m) => m.PaymentsListPage),
      },
      {
        path: 'payments/:id',
        loadComponent: () => import('./features/payments/payment-detail-page').then((m) => m.PaymentDetailPage),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
