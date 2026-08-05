import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { MessageService } from 'primeng/api';
import { catchError, throwError } from 'rxjs';
import { TranslationService } from '../i18n/translation.service';
import type { ApiError } from '../api/api.service';

/**
 * Surfaces backend errors as toasts. The backend returns a stable `code`; we map
 * it to a localized message via i18n (falling back to the server message). 401s are
 * left for the auth flow (Phase 2) to handle rather than toasting here.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const toast = inject(MessageService);
  const i18n = inject(TranslationService);

  return next(req).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status !== 401) {
        const apiError = err.error as ApiError | undefined;
        const code = apiError?.code;
        // errors.<CODE> if a translation exists, else the server message, else a generic key.
        const localized = code ? i18n.translate(`errors.${code}`) : '';
        const message =
          localized && localized !== `errors.${code}`
            ? localized
            : apiError?.message || i18n.translate('errors.GENERIC');

        toast.add({
          severity: 'error',
          summary: i18n.translate('common.error'),
          detail: message,
          life: 5000,
        });
      }
      return throwError(() => err);
    }),
  );
};
