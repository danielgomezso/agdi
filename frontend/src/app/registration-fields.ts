import { TranslationService } from './core/translation.service';
import { Component, inject, computed, input, signal } from '@angular/core';
import { addDays, ageOn, today } from './core/dates';
import { Branch, MembershipPackage } from './core/models';

@Component({
  selector: 'app-registration-fields',
  styles: `
    :host {
      display: grid;
      gap: 1rem;
      align-items: start;
    }
    @media (min-width: 760px) {
      :host:has(aside) {
        grid-template-columns: minmax(0, 2fr) minmax(12rem, 1fr);
      }
    }
    aside {
      border-top: 0.25rem solid var(--brand-accent);
    }
    h2 {
      margin-top: 0;
    }
    ul {
      padding-left: 1.1rem;
      line-height: 1.55;
    }
  `,
  template: `
    <div class="form-grid">
      <label
        >{{ language.text('Nombre') }}
        <input name="firstName" autocomplete="given-name" required maxlength="80"
      /></label>
      <label
        >{{ language.text('Apellidos') }}
        <input name="lastName" autocomplete="family-name" required maxlength="100"
      /></label>
      <label
        >{{ language.text('Correo electrónico') }}
        <input name="email" type="email" autocomplete="email" required maxlength="254" />
      </label>
      <label
        >{{ language.text('Contraseña') }}
        <input
          name="password"
          type="password"
          autocomplete="new-password"
          required
          #password
          minlength="8"
          (input)="passwordLength.set(password.value.length)"
          [attr.aria-describedby]="
            passwordLength() > 0 && passwordLength() < 8 ? 'password-hint' : null
          "
          maxlength="72"
        />
        @if (passwordLength() > 0 && passwordLength() < 8) {
          <small id="password-hint" aria-live="polite">{{
            language.text('Mínimo de 8 caracteres.')
          }}</small>
        }
      </label>
      <label
        >{{ language.text('Fecha de nacimiento') }}
        <input
          #birth
          name="birthDate"
          type="date"
          [max]="latestBirthDate"
          required
          (input)="birthDate.set(birth.value)"
        />
        <span class="age" aria-live="polite">
          @if (age() !== null) {
            {{ language.text('{0} años', language.text(age())) }}
          }
        </span>
      </label>
      <label
        >{{ language.text('Sede') }}
        <select name="branchId" required>
          <option value="">{{ language.text('Selecciona una sede') }}</option>
          @for (branch of branches(); track branch.id) {
            <option [value]="branch.id">{{ branch.name }}</option>
          }
        </select>
      </label>
      <label
        >{{ language.text('Plan de membresía') }}
        <select #planSelect name="packageId" required (change)="planId.set(+planSelect.value)">
          <option value="">{{ language.text('Selecciona un plan') }}</option>
          @for (plan of packages(); track plan.id) {
            <option [value]="plan.id">{{ language.text(plan.name) }}</option>
          }
        </select>
      </label>
    </div>
    @if (selectedPlan(); as plan) {
      <aside class="card" aria-live="polite">
        <h2>{{ language.text(plan.name) }}</h2>
        <strong>{{
          language.text(
            '{0} / mes',
            language.formatAmount((plan.price * 30) / plan.durationDays, plan.currencyCode)
          )
        }}</strong>
        @if (plan.durationDays !== 30) {
          <p>
            {{
              language.text(
                'Equivalente mensual. Total por {0} días: {1}.',
                plan.durationDays,
                language.formatAmount(plan.price, plan.currencyCode)
              )
            }}
          </p>
        }
        <ul [attr.aria-label]="language.text('Beneficios incluidos')">
          @for (benefit of benefits(); track $index) {
            <li>{{ language.text(benefit) }}</li>
          }
        </ul>
      </aside>
    }
  `,
})
export class RegistrationFields {
  protected readonly language = inject(TranslationService);
  readonly branches = input.required<Branch[]>();
  readonly packages = input.required<MembershipPackage[]>();
  protected readonly passwordLength = signal(0);
  protected readonly planId = signal(0);
  protected readonly selectedPlan = computed(() =>
    this.packages().find((plan) => plan.id === this.planId()),
  );
  protected readonly benefits = computed(() =>
    this.language
      .text(this.selectedPlan()?.description)
      .split(/[,;\n]|\s+(?:y|and)\s+/)
      .map((part) => part.trim())
      .filter(Boolean),
  );
  protected readonly birthDate = signal('');
  protected readonly age = computed(() => ageOn(this.birthDate()));
  protected readonly latestBirthDate = addDays(today(), -1);

  resetAge(): void {
    this.birthDate.set('');
    this.planId.set(0);
    this.passwordLength.set(0);
  }
}
