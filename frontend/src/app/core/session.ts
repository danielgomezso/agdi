import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { Role, Token } from './models';

interface Session {
  accessToken: string;
  role: Role;
  expiresAt: number;
}

const storageKey = `agdi.session.${environment.useMock ? 'demo' : 'api'}`;

@Injectable({ providedIn: 'root' })
export class SessionStore {
  private readonly value = signal(this.restore());
  private expiryTimer?: ReturnType<typeof setTimeout>;
  readonly role = computed(() => this.current()?.role ?? null);

  constructor() {
    const session = this.value();
    if (session) this.scheduleExpiry(session);
  }

  current(): Session | null {
    const session = this.value();
    return session && session.expiresAt > Date.now() ? session : null;
  }

  start(token: Token): void {
    const session = {
      accessToken: token.accessToken,
      role: token.role,
      expiresAt: Date.now() + token.expiresIn * 1000,
    };
    sessionStorage.setItem(storageKey, JSON.stringify(session));
    this.value.set(session);
    this.scheduleExpiry(session);
  }

  clear(): void {
    clearTimeout(this.expiryTimer);
    sessionStorage.removeItem(storageKey);
    this.value.set(null);
  }

  private scheduleExpiry(session: Session): void {
    clearTimeout(this.expiryTimer);
    this.expiryTimer = setTimeout(
      () => {
        this.clear();
        const router = this.router;
        if (
          router.url.startsWith('/portal') ||
          router.url.startsWith('/admin') ||
          router.url.startsWith('/staff')
        ) {
          void router.navigate(['/login']);
        }
      },
      Math.max(0, session.expiresAt - Date.now()),
    );
  }

  private readonly router = inject(Router);

  private restore(): Session | null {
    try {
      const session: Session | null = JSON.parse(sessionStorage.getItem(storageKey) ?? 'null');
      if (
        session &&
        typeof session.accessToken === 'string' &&
        session.expiresAt > Date.now() &&
        ['ADMIN', 'TRAINER', 'NUTRITIONIST', 'CLIENT'].includes(session.role)
      ) {
        return session;
      }
    } catch {
      // Recover from invalid data in the current tab.
    }
    sessionStorage.removeItem(storageKey);
    return null;
  }
}

export function homeFor(role: Role): string {
  switch (role) {
    case 'ADMIN':
      return '/admin';
    case 'CLIENT':
      return '/portal';
    case 'TRAINER':
      return '/staff/training';
    case 'NUTRITIONIST':
      return '/staff/nutrition';
  }
}

export const roleGuard: CanActivateFn = (route) => {
  const session = inject(SessionStore).current();
  const router = inject(Router);
  const roles = route.data['roles'] as Role[];
  if (!session) return router.createUrlTree(['/login']);
  return roles.includes(session.role) || router.createUrlTree([homeFor(session.role)]);
};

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
