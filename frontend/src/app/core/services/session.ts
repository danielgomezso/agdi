import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { environment } from '../../../environments/environment';
import { Role, Token } from '../models/models';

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
