import { socialLink } from '../../shared/utils/social-link';
import { InstagramIcon } from '../../shared/components/instagram-icon';
import { TranslationService } from '../../core/i18n/translation.service';
import { OperationFeedback } from '../../shared/components/operation-feedback';
import { Component, computed, inject, signal } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { BranchStatus } from '../../core/services/branch-status';
import { GymApi, Operation } from '../../core/services/gym-api';
import { weekdays } from '../../core/i18n/labels';
import { Branch, LandingContent, MembershipPackage } from '../../core/models/models';
import { HeroCarousel } from './hero-carousel';
import { SequenceReveal } from '../../shared/directives/sequence-reveal';
import { ScrollSequence } from './scroll-sequence';

@Component({
  imports: [
    InstagramIcon,
    OperationFeedback,
    HeroCarousel,
    RouterLink,
    ScrollSequence,
    SequenceReveal,
  ],
  providers: [BranchStatus],
  host: { class: 'brand-page vida-page landing-page' },
  templateUrl: './landing.html',
  styleUrl: './landing.scss',
})
export class Landing {
  protected readonly socialLink = socialLink;
  protected readonly language = inject(TranslationService);
  private readonly api = inject(GymApi);
  private readonly sanitizer = inject(DomSanitizer);
  protected readonly branchStatus = inject(BranchStatus);
  protected readonly content = signal<LandingContent | null>(null);
  protected readonly branches = signal<Branch[]>([]);
  protected readonly packages = signal<MembershipPackage[]>([]);
  protected readonly operation = new Operation();
  protected readonly weekdays = weekdays;
  protected readonly benefits = computed(() => this.cards(this.content()?.benefits));
  protected readonly team = computed(() => this.cards(this.content()?.story?.team));
  protected readonly locations = computed(() =>
    this.branches().map((branch) => {
      const address = this.content()?.demoNotice
        ? branch.name.replace(/^Vida Fitness\s*/, '')
        : branch.address;
      const query = encodeURIComponent(`${address}, Costa Rica`);
      return {
        branch,
        hours: weekdays.map((_, index) =>
          branch.schedules.filter((item) => item.isoDayOfWeek === index + 1),
        ),
        link:
          this.googleMapsLink(branch.mapsUrl) ??
          `https://www.google.com/maps/search/?api=1&query=${query}`,
        embed: this.sanitizer.bypassSecurityTrustResourceUrl(
          `https://www.google.com/maps?q=${query}&output=embed`,
        ),
      };
    }),
  );

  constructor() {
    void this.load();
  }

  protected scrollToSection(event: MouseEvent, id: string): void {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    document.getElementById(id)?.scrollIntoView({
      behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth',
      block: 'start',
    });
  }

  protected load(): Promise<void> {
    return this.operation.run(async () => {
      const [content, branches, packages] = await Promise.all([
        this.api.landing(),
        this.api.branches(),
        this.api.packages(),
      ]);
      this.content.set(content);
      this.branches.set(branches);
      this.packages.set(packages);
    });
  }

  private googleMapsLink(value?: string | null): string | null {
    if (!value) return null;
    try {
      const url = new URL(value);
      const google = ['www.google.com', 'google.com'].includes(url.hostname);
      const maps = url.pathname === '/maps' || url.pathname.startsWith('/maps/');
      return url.protocol === 'https:' &&
        !url.username &&
        !url.password &&
        (url.hostname === 'maps.app.goo.gl' || (google && maps))
        ? url.href
        : null;
    } catch {
      return null;
    }
  }

  private cards(value?: string | null): string[][] {
    return (value ?? '')
      .split(/[;\n]/)
      .map((entry) => entry.split('|').map((part) => part.trim()))
      .filter(([title, detail]) => Boolean(title && detail));
  }
}
