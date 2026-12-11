import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { SessionStore } from '../services/session';

export const jwtInterceptor: HttpInterceptorFn = (request, next) => {
  const url = request.url;
  const base = environment.apiBaseUrl;
  const isApiRequest = url.startsWith(`${base}/`);
  const isPublic = /^\/(?:auth\/|landing(?:\?|$)|branches(?:\?|$)|status(?:\?|$))/.test(
    url.slice(base.length),
  );
  if (environment.useMock || !isApiRequest || isPublic) return next(request);

  const store = inject(SessionStore);
  const router = inject(Router);
  const session = store.current();
  if (!session) return next(request);

  const authenticated = request.clone({
    setHeaders: { Authorization: `Bearer ${session.accessToken}` },
  });
  return next(authenticated).pipe(
    tap({
      error: (error: unknown) => {
        if (
          error instanceof HttpErrorResponse &&
          error.status === 401 &&
          store.current() === session
        ) {
          store.clear();
          void router.navigate(['/login']);
        }
      },
    }),
  );
};
