import { DOCUMENT } from '@angular/common';
import { DestroyRef, Injectable, inject, signal } from '@angular/core';

type Theme = 'light' | 'dark';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly document = inject(DOCUMENT);
  private nextBoundary = 0;
  readonly current = signal<Theme>('light');

  constructor() {
    this.refresh();
    const timer = window.setInterval(() => this.refresh(), 60_000);
    const onResume = () => this.refresh();
    this.document.addEventListener('visibilitychange', onResume);
    inject(DestroyRef).onDestroy(() => {
      clearInterval(timer);
      this.document.removeEventListener('visibilitychange', onResume);
    });
  }

  toggle(): void {
    this.refresh();
    this.apply(this.current() === 'dark' ? 'light' : 'dark');
  }

  private refresh(): void {
    const now = new Date();
    const hour = now.getHours();
    const night = hour < 6 || hour >= 18;
    const boundary = new Date(now);
    boundary.setHours(hour < 6 ? 6 : hour < 18 ? 18 : 30, 0, 0, 0);
    if (boundary.getTime() === this.nextBoundary) return;
    this.nextBoundary = boundary.getTime();
    this.apply(night ? 'dark' : 'light');
  }

  private apply(theme: Theme): void {
    this.current.set(theme);
    this.document.documentElement.dataset['theme'] = theme;
  }
}
