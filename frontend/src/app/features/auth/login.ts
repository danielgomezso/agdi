import { TranslationService } from '../../core/i18n/translation.service';
import { OperationFeedback } from '../../shared/components/operation-feedback';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { demoAccounts, DemoAccountId } from '../../core/mock/demo-data';
import { credentials, formData, registration } from '../../shared/utils/form-data';
import { GymApi, Operation } from '../../core/services/gym-api';
import { Branch, MembershipPackage, Token } from '../../core/models/models';
import { homeFor, SessionStore } from '../../core/services/session';
import { RegistrationFields } from '../../shared/components/registration-fields';

@Component({
  imports: [OperationFeedback, RegistrationFields, RouterLink],
  host: { class: 'brand-page vida-page login-page' },
  templateUrl: './login.html',
  styleUrl: './login.scss',
})
export class Login {
  protected readonly language = inject(TranslationService);
  private readonly api = inject(GymApi);
  private readonly view = inject(DestroyRef);
  private readonly sessions = inject(SessionStore);
  private readonly router = inject(Router);
  protected readonly useMock = this.api.useMock;
  protected readonly demos = demoAccounts;
  protected readonly registering = signal(false);
  protected readonly catalog = signal<{ branches: Branch[]; packages: MembershipPackage[] } | null>(
    null,
  );
  protected readonly operation = new Operation();
  protected readonly catalogLoad = new Operation();

  constructor() {
    if (inject(ActivatedRoute).snapshot.data['registering']) void this.showRegistration(true);
  }

  protected async showRegistration(registering: boolean): Promise<void> {
    this.registering.set(registering);
    this.operation.clear();
    if (registering && !this.catalog()) {
      await this.catalogLoad.run(async () => {
        const [branches, packages] = await Promise.all([this.api.branches(), this.api.packages()]);
        this.catalog.set({ branches, packages });
      });
    }
  }

  protected submit(event: SubmitEvent): void {
    const data = formData(event);
    const registering = this.registering();
    void this.authenticate(() =>
      registering ? this.api.register(registration(data)) : this.api.login(credentials(data)),
    );
  }

  protected quickLogin(id: DemoAccountId): void {
    void this.authenticate(() => this.api.quickLogin(id));
  }

  private authenticate(getToken: () => Promise<Token>): Promise<void> {
    return this.operation.run(async () => {
      const token = await getToken();
      if (this.view.destroyed) return;
      this.sessions.start(token);
      await this.router.navigate([homeFor(token.role)]);
    });
  }
}
