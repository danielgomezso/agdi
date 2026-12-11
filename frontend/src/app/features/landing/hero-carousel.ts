import { TranslationService } from '../../core/i18n/translation.service';
import { Component, DestroyRef, computed, effect, inject, input, signal } from '@angular/core';
import { defaultHeroImages, heroSlides } from '../../core/models/landing-design';

const slideDuration = 6500;

@Component({
  selector: 'app-hero-carousel',
  templateUrl: './hero-carousel.html',
  styleUrl: './hero-carousel.scss',
})
export class HeroCarousel {
  protected readonly language = inject(TranslationService);
  readonly images = input<string | null>();
  private readonly failed = signal<string[]>([]);
  protected readonly slides = computed(() => {
    const configured = heroSlides(this.images() ?? '');
    const slides = (configured.length ? configured : heroSlides(defaultHeroImages)).filter(
      (slide) => !this.failed().includes(slide.source),
    );
    return slides.length ? slides : heroSlides(defaultHeroImages).slice(0, 1);
  });
  protected readonly selected = signal(0);
  protected readonly active = computed(() => this.selected() % this.slides().length);
  protected readonly hovered = signal(false);
  protected readonly focused = signal(false);
  protected readonly playing = signal(!matchMedia('(prefers-reduced-motion: reduce)').matches);

  constructor() {
    const motion = matchMedia('(prefers-reduced-motion: reduce)');
    const onMotionChange = (event: MediaQueryListEvent) => this.playing.set(!event.matches);
    motion.addEventListener('change', onMotionChange);
    inject(DestroyRef).onDestroy(() => motion.removeEventListener('change', onMotionChange));

    effect((cleanup) => {
      const index = this.active();
      if (this.slides().length < 2 || !this.playing() || this.hovered() || this.focused()) return;
      const timer = window.setTimeout(() => this.select(index + 1), slideDuration);
      cleanup(() => window.clearTimeout(timer));
    });
  }

  protected select(index: number): void {
    const count = this.slides().length;
    this.selected.set((index + count) % count);
  }

  protected markUnavailable(source: string): void {
    if (this.failed().includes(source)) return;
    this.failed.update((failed) => [...failed, source]);
  }
}
