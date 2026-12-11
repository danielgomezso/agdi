import { Component } from '@angular/core';

@Component({
  selector: 'app-instagram-icon',
  host: { 'aria-hidden': 'true' },
  styles: ':host, svg { display: block; }',
  template: `
    <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
      <rect x="3" y="3" width="18" height="18" rx="5" />
      <circle cx="12" cy="12" r="4" />
      <circle cx="17.5" cy="6.5" r="1" fill="currentColor" stroke="none" />
    </svg>
  `,
})
export class InstagramIcon {}
