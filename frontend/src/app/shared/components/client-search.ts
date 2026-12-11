import { Component, inject, input, model } from '@angular/core';
import { TranslationService } from '../../core/i18n/translation.service';
import { Profile } from '../../core/models/models';

function normalize(value: string): string {
  return value.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
}

export function matchesClient(
  client: Pick<Profile, 'firstName' | 'lastName' | 'email'>,
  branch: string,
  query: string,
): boolean {
  const term = normalize(query.trim());
  return [`${client.firstName} ${client.lastName}`, client.email, branch].some((value) =>
    normalize(value).includes(term),
  );
}

@Component({
  selector: 'app-client-search',
  styles: `
    .client-search {
      display: flex;
      align-items: center;
      gap: 0.65rem;

      input {
        flex: 1;
        min-width: 0;
      }
      svg {
        flex-shrink: 0;
      }
    }
  `,
  template: `
    <div class="client-search" role="search">
      <svg
        width="20"
        height="20"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.6"
        stroke-linecap="round"
        aria-hidden="true"
      >
        <circle cx="10" cy="10" r="6.5" />
        <path d="m15 15 5 5" />
      </svg>
      <input
        #filter
        type="search"
        [disabled]="disabled()"
        [value]="query()"
        (input)="query.set(filter.value)"
        [attr.aria-label]="language.text('Buscar clientes')"
        [placeholder]="language.text('Buscar por nombre, correo o sede')"
      />
      @if (query()) {
        <button
          class="action secondary small"
          type="button"
          [disabled]="disabled()"
          (click)="query.set(''); filter.focus()"
        >
          {{ language.text('Limpiar') }}
        </button>
      }
    </div>
  `,
})
export class ClientSearch {
  protected readonly language = inject(TranslationService);
  readonly disabled = input(false);
  readonly query = model('');
}
