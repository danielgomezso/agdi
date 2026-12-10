import { Component, input } from '@angular/core';
import { Operation } from './gym-api';

@Component({
  selector: 'app-operation-feedback',
  template: `
    @if (operation().feedback(); as message) {
      <div class="feedback" [class]="message.kind">
        <span [attr.role]="message.kind === 'success' ? 'status' : 'alert'">{{
          message.text
        }}</span>
        <button
          type="button"
          class="feedback-close"
          aria-label="Cerrar aviso"
          (click)="operation().dismiss()"
        >
          ×
        </button>
      </div>
    }
  `,
})
export class OperationFeedback {
  readonly operation = input.required<Operation>();
}
