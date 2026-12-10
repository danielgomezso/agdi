import { Component, computed, input, signal } from '@angular/core';
import { addDays, ageOn, today } from './core/dates';
import { Branch, MembershipPackage } from './core/models';

@Component({
  selector: 'app-registration-fields',
  host: { class: 'form-grid' },
  template: `
    <label
      >Nombre <input name="firstName" autocomplete="given-name" required maxlength="80"
    /></label>
    <label
      >Apellidos <input name="lastName" autocomplete="family-name" required maxlength="100"
    /></label>
    <label
      >Correo electrónico
      <input name="email" type="email" autocomplete="email" required maxlength="254" />
    </label>
    <label
      >Contraseña
      <input
        name="password"
        type="password"
        autocomplete="new-password"
        required
        minlength="12"
        maxlength="72"
      />
      <small>Al menos 12 caracteres y hasta 72 bytes.</small>
    </label>
    <label
      >Fecha de nacimiento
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
          {{ age() }} años
        }
      </span>
    </label>
    <label
      >Sede
      <select name="branchId" required>
        <option value="">Selecciona una sede</option>
        @for (branch of branches(); track branch.id) {
          <option [value]="branch.id">{{ branch.name }}</option>
        }
      </select>
    </label>
    <label
      >Plan de membresía
      <select name="packageId" required>
        <option value="">Selecciona un plan</option>
        @for (plan of packages(); track plan.id) {
          <option [value]="plan.id">{{ plan.name }}</option>
        }
      </select>
    </label>
  `,
})
export class RegistrationFields {
  readonly branches = input.required<Branch[]>();
  readonly packages = input.required<MembershipPackage[]>();
  protected readonly birthDate = signal('');
  protected readonly age = computed(() => ageOn(this.birthDate()));
  protected readonly latestBirthDate = addDays(today(), -1);

  resetAge(): void {
    this.birthDate.set('');
  }
}
