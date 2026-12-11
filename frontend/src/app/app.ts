import { InstagramIcon } from './instagram-icon';
import { ThemeService } from './core/theme.service';
import { TranslationService } from './core/translation.service';
import { OperationFeedback } from './core/operation-feedback';
import { Component, computed, effect, DestroyRef, inject } from '@angular/core';
import {
  NavigationStart,
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet,
  isActive,
} from '@angular/router';
import { GymApi, Operation } from './core/gym-api';
import { roleLabels } from './core/labels';
import { homeFor, SessionStore } from './core/session';

@Component({
  imports: [InstagramIcon, OperationFeedback, RouterLink, RouterLinkActive, RouterOutlet],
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
  protected readonly theme = inject(ThemeService);
  protected readonly language = inject(TranslationService);
  private readonly api = inject(GymApi);
  private readonly sessions = inject(SessionStore);
  private readonly router = inject(Router);
  protected readonly useMock = this.api.useMock;
  protected readonly instagramUrl = this.api.instagramUrl;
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
  protected readonly feedback = new Operation();

  constructor() {
    effect(() => {
      this.router.lastSuccessfulNavigation();
      let route = this.router.routerState.snapshot.root;
      while (route.firstChild) route = route.firstChild;
      document.title = this.language.text(route.title ?? 'Vida Fitness');
    });
    this.api.initializeDemo();
    const navigation = this.router.events.subscribe((event) => {
      if (event instanceof NavigationStart) this.feedback.clear();
    });
    inject(DestroyRef).onDestroy(() => navigation.unsubscribe());
  }

  protected signOut(): void {
    this.sessions.clear();
    void this.router.navigate(['/login']);
  }

  protected async resetDemo(): Promise<void> {
    this.api.resetDemo();
    this.sessions.clear();
    await this.router.navigate([this.onLanding() ? '/login' : '/']);
    this.feedback.showNotice('Datos de demostración reiniciados.');
  }
}
