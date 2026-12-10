import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet, isActive } from '@angular/router';
import { GymApi } from './core/gym-api';
import { roleLabels } from './core/labels';
import { homeFor, SessionStore } from './core/session';

@Component({
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  selector: 'app-root',
  host: {
    '[style.--vida-green]': 'vidaTheme().accent',
    '[style.--vida-charcoal]': 'vidaTheme().dark',
    '[style.--vida-white]': 'vidaTheme().light',
  },
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  private readonly api = inject(GymApi);
  private readonly sessions = inject(SessionStore);
  private readonly router = inject(Router);
  protected readonly useMock = this.api.useMock;
  protected readonly vidaTheme = this.api.vidaTheme;
  protected readonly onLanding = isActive('/', this.router, {
    paths: 'exact',
    queryParams: 'ignored',
    matrixParams: 'ignored',
    fragment: 'ignored',
  });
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
    void this.router.navigate([this.onLanding() ? '/login' : '/']);
    this.notice.set('Datos de demostración reiniciados.');
  }
}
