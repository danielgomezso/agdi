import { TranslationService } from '../../core/i18n/translation.service';
import { Component, inject, input } from '@angular/core';
import { Operation } from '../../core/services/gym-api';

@Component({
  selector: 'app-operation-feedback',
  template: `
    @if (operation().feedback(); as message) {
      <div class="feedback" [class]="message.kind">
        <span [attr.role]="message.kind === 'success' ? 'status' : 'alert'">{{
          language.text(message.text)
        }}</span>
        <button
          type="button"
          class="feedback-close"
          [attr.aria-label]="language.text('Cerrar aviso')"
          (click)="operation().dismiss()"
        >
          ×
        </button>
      </div>
    }
  `,
})
export class OperationFeedback {
  protected readonly language = inject(TranslationService);
  readonly operation = input.required<Operation>();
}
