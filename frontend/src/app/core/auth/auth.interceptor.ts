import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, finalize, map, shareReplay, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Shared in-flight refresh so concurrent 401s trigger only one refresh call. */
let refreshInFlight: Observable<string> | null = null;

function isAuthEndpoint(url: string): boolean {
  return url.includes('/auth/login') || url.includes('/auth/refresh') || url.includes('/auth/logout');
}

/**
 * Attaches the Bearer access token to API requests and transparently refreshes it
 * once on a 401 (single-flight), retrying the original request. If refresh fails the
 * user is logged out and sent to /login.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const token = auth.accessToken;
  const authed =
    token && !isAuthEndpoint(req.url)
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req;

  return next(authed).pipe(
    catchError((err: HttpErrorResponse) => {
      const canRefresh =
        err.status === 401 && !isAuthEndpoint(req.url) && !!auth.refreshToken;

      if (!canRefresh) {
        return throwError(() => err);
      }

      if (!refreshInFlight) {
        refreshInFlight = auth.refresh().pipe(
          map((res) => res.accessToken),
          finalize(() => (refreshInFlight = null)),
          shareReplay(1),
        );
      }

      return refreshInFlight.pipe(
        switchMap((newToken) =>
          next(req.clone({ setHeaders: { Authorization: `Bearer ${newToken}` } })),
        ),
        catchError((refreshErr) => {
          auth.logout();
          void router.navigate(['/login']);
          return throwError(() => refreshErr);
        }),
      );
    }),
  );
};
