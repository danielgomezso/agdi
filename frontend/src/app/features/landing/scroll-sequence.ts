import {
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  inject,
  viewChild,
} from '@angular/core';

const frameCount = 120;
const preloadLimit = 4;

@Component({
  selector: 'app-scroll-sequence',
  template: '<canvas #screen aria-hidden="true"></canvas>',
  styles: `
    :host {
      display: block;
      height: 100vh;
      height: 100svh;
      background: var(--vida-charcoal);
    }

    canvas {
      display: block;
      width: 100%;
      height: 100%;
    }
  `,
})
export class ScrollSequence {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private readonly screen = viewChild.required<ElementRef<HTMLCanvasElement>>('screen');
  private readonly destroy = inject(DestroyRef);

  constructor() {
    afterNextRender(() => this.initialize());
  }

  private initialize(): void {
    const stage = this.host.parentElement;
    const canvas = this.screen().nativeElement;
    const context = canvas.getContext('2d');
    if (!stage || !context) return;

    const motion = matchMedia('(prefers-reduced-motion: reduce)');
    const frames = new Map<number, Blob>();
    const downloads = new AbortController();
    const attempted = new Set<number>();
    let pending = 0;
    let decoding = false;
    let decoded: { index: number; image: ImageBitmap } | undefined;
    let nearViewport = false;
    let target = 1;
    let displayed = 0;
    let animation = 0;

    const preload = () => {
      if (!nearViewport) return;
      const limit = motion.matches ? 1 : frameCount;
      while (pending < preloadLimit) {
        let next = 0;
        for (let index = 1; index <= limit; index++) {
          if (
            !attempted.has(index) &&
            (!next || Math.abs(index - target) < Math.abs(next - target))
          ) {
            next = index;
          }
        }
        if (!next) return;

        const index = next;
        attempted.add(index);
        pending++;
        const url = new URL(
          `assets/sequence/ezgif-frame-${String(index).padStart(3, '0')}.jpg`,
          document.baseURI,
        );
        void fetch(url, { signal: downloads.signal })
          .then(async (response) => {
            if (response.ok) frames.set(index, await response.blob());
          })
          .catch(() => undefined)
          .finally(() => {
            pending--;
            schedule();
          });
      }
    };

    const render = () => {
      animation = 0;
      if (!nearViewport) return;

      const bounds = stage.getBoundingClientRect();
      const distance = Math.max(1, bounds.height - this.host.clientHeight);
      const progress = Math.max(0, Math.min(1, -bounds.top / distance));
      target = motion.matches ? 1 : 1 + Math.round(progress * (frameCount - 1));
      preload();

      let nearest = 0;
      for (const index of frames.keys()) {
        if (motion.matches && index !== 1) continue;
        if (!nearest || Math.abs(index - target) < Math.abs(nearest - target)) nearest = index;
      }
      const frame = frames.get(nearest);
      if (frame && nearest !== decoded?.index && !decoding) {
        decoding = true;
        void createImageBitmap(frame)
          .then((image) => {
            if (downloads.signal.aborted) {
              image.close();
              return;
            }
            decoded?.image.close();
            decoded = { index: nearest, image };
          })
          .catch(() => frames.delete(nearest))
          .finally(() => {
            decoding = false;
            schedule();
          });
      }
      const ratio = Math.min(window.devicePixelRatio || 1, 1.5);
      const width = Math.round(this.host.clientWidth * ratio);
      const height = Math.round(this.host.clientHeight * ratio);
      const resized = canvas.width !== width || canvas.height !== height;
      if (resized) {
        canvas.width = width;
        canvas.height = height;
      }
      const current = motion.matches && decoded?.index !== 1 ? undefined : decoded;
      const index = current?.index ?? 0;
      if (index === displayed && !resized) return;
      displayed = index;
      const image = current?.image;
      if (!image) {
        context.clearRect(0, 0, width, height);
        return;
      }
      const scale = Math.max(width / image.width, height / image.height);
      const imageWidth = image.width * scale;
      const imageHeight = image.height * scale;
      context.drawImage(
        image,
        (width - imageWidth) / 2,
        (height - imageHeight) / 2,
        imageWidth,
        imageHeight,
      );
    };

    const schedule = () => {
      if (nearViewport && !animation && !downloads.signal.aborted) {
        animation = requestAnimationFrame(render);
      }
    };
    const visibility = new IntersectionObserver(
      ([entry]) => {
        nearViewport = entry.isIntersecting;
        schedule();
      },
      { rootMargin: '400px 0px' },
    );
    visibility.observe(stage);
    const resize = new ResizeObserver(schedule);
    resize.observe(stage);
    resize.observe(this.host);
    window.addEventListener('scroll', schedule, { passive: true });
    motion.addEventListener('change', schedule);

    this.destroy.onDestroy(() => {
      downloads.abort();
      decoded?.image.close();
      visibility.disconnect();
      resize.disconnect();
      window.removeEventListener('scroll', schedule);
      motion.removeEventListener('change', schedule);
      cancelAnimationFrame(animation);
    });
  }
}
