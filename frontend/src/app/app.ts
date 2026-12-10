import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { GymApi } from './core/gym-api';
import { roleLabels } from './core/labels';
import { homeFor, SessionStore } from './core/session';

@Component({
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  private readonly api = inject(GymApi);
  private readonly sessions = inject(SessionStore);
  private readonly router = inject(Router);
  protected readonly useMock = this.api.useMock;
  protected readonly role = this.sessions.role;
  protected readonly roleLabels = roleLabels;
  protected readonly workspace = computed(() => {
    const role = this.role();
    return role ? homeFor(role) : '/login';
  });
  protected readonly notice = signal('');

  constructor() {
    this.api.initializeDemo();
  }

  protected signOut(): void {
    this.notice.set('');
    this.sessions.clear();
    void this.router.navigate(['/login']);
  }

  protected resetDemo(): void {
    this.api.resetDemo();
    this.sessions.clear();
    void this.router.navigate([this.router.url === '/' ? '/login' : '/']);
    this.notice.set('Datos de demostración reiniciados.');
  }
}
