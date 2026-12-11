import { afterNextRender, DestroyRef, Directive, ElementRef, inject } from '@angular/core';

@Directive({ selector: '[appSequenceReveal]' })
export class SequenceReveal {
  constructor() {
    const element = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
    const destroy = inject(DestroyRef);
    afterNextRender(() => {
      const observer = new IntersectionObserver(
        ([entry]) => {
          element.classList.toggle('in-view', entry.isIntersecting);
          element.classList.add('reveal-ready');
        },
        { rootMargin: '-8% 0px', threshold: 0 },
      );
      observer.observe(element);
      destroy.onDestroy(() => observer.disconnect());
    });
  }
}
