import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { branchTimestamp, today } from './core/dates';
import { credentials, formData, person, registration } from './core/form-data';
import { GymApi, Operation } from './core/gym-api';
import {
  coveredThisMonth,
  formatAmount,
  membershipLabels,
  overdueModes,
  paymentLabels,
  paymentMethods,
  requestLabels,
  requestTitle,
} from './core/labels';
import {
  Billing,
  Branch,
  ChangeRequest,
  MembershipPackage,
  NutritionAccess,
  OverdueOverride,
  PaymentMethod,
  Profile,
  StaffRole,
  StaffAttendanceReport,
} from './core/models';
import { RegistrationFields } from './registration-fields';

@Component({
  imports: [RegistrationFields],
  host: { class: 'brand-page agdi-page' },
  templateUrl: './administration.html',
})
export class Administration {
  private readonly api = inject(GymApi);
  protected readonly loadOperation = new Operation();
  protected readonly billingOperation = new Operation();
  protected readonly operation = new Operation();
  protected readonly serviceCheck = new Operation();
  protected readonly attendanceOperation = new Operation();
  protected readonly attendance = signal<StaffAttendanceReport | null>(null);
  protected readonly attendanceMonth = today().slice(0, 7);
  protected readonly branchTimestamp = branchTimestamp;
  protected readonly profile = signal<Profile | null>(null);
  protected readonly clients = signal<Profile[]>([]);
  protected readonly branches = signal<Branch[]>([]);
  protected readonly packages = signal<MembershipPackage[]>([]);
  protected readonly requests = signal<ChangeRequest[]>([]);
  protected readonly pendingRequests = computed(
    () => this.requests().filter((item) => item.status === 'PENDING').length,
  );
  protected readonly selectedClient = signal(0);
  protected readonly details = signal<{ billing: Billing; nutrition: NutritionAccess } | null>(
    null,
  );
  protected readonly paymentMethods = paymentMethods;
  protected readonly overdueModes = overdueModes;
  protected readonly membershipLabels = membershipLabels;
  protected readonly paymentLabels = paymentLabels;
  protected readonly requestTitle = requestTitle;
  protected readonly requestLabels = requestLabels;
  protected readonly formatAmount = formatAmount;
  protected readonly coveredThisMonth = coveredThisMonth;

  constructor() {
    void this.load();
    const timer = setInterval(() => void this.refreshRequests(), 30_000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  private async refreshRequests(): Promise<void> {
    if (!this.profile() || this.loadOperation.busy() || this.operation.busy()) return;
    const previous = this.requests();
    try {
      const requests = await this.api.changeRequests(true);
      if (this.requests() === previous && !this.operation.busy()) this.requests.set(requests);
    } catch {
      // Keep the last successful list while the service reconnects.
    }
  }

  protected load(): Promise<void> {
    return this.loadOperation.run(async () => {
      const [profile, clients, branches, packages, requests] = await Promise.all([
        this.api.profile(),
        this.api.clients(),
        this.api.branches(),
        this.api.packages(),
        this.api.changeRequests(true),
      ]);
      this.profile.set(profile);
      this.clients.set(clients);
      this.branches.set(branches);
      this.packages.set(packages);
      this.requests.set(requests);
    });
  }

  protected loadAttendance(event: SubmitEvent): void {
    const data = formData(event);
    void this.attendanceOperation.run(async () => {
      this.attendance.set(null);
      const month = String(data.get('month'));
      const branchId = Number(data.get('branchId')) || undefined;
      this.attendance.set(await this.api.staffAttendance(month, branchId));
    });
  }

  protected staffName(id: number): string {
    const staff = this.attendance()?.totals.find((item) => item.staffId === id);
    return staff ? `${staff.firstName} ${staff.lastName}` : `Personal ${id}`;
  }

  protected branchFor(id: number): Branch | undefined {
    return this.branches().find((branch) => branch.id === id);
  }

  protected clientName(id: number): string {
    const client = this.clients().find((item) => item.id === id);
    return client ? `${client.firstName} ${client.lastName}` : 'Cliente';
  }

  protected targetName(request: ChangeRequest): string {
    const collection = request.type === 'BRANCH' ? this.branches() : this.packages();
    return collection.find((item) => item.id === request.targetId)?.name ?? 'Destino';
  }

  protected selectClient(value: string): void {
    this.selectedClient.set(Number(value));
    void this.loadDetails();
  }

  protected loadDetails(): Promise<void> {
    return this.billingOperation.run(async () => {
      this.details.set(null);
      const id = this.selectedClient();
      if (!id) return;
      const [billing, nutrition] = await Promise.all([
        this.api.billing(id),
        this.api.clientNutrition(id),
      ]);
      this.details.set({ billing, nutrition });
    });
  }

  protected recordPayment(event: SubmitEvent): void {
    const data = formData(event);
    void this.operation.run(async () => {
      const id = this.selectedClient();
      await this.api.recordPayment(id, data.get('method') as PaymentMethod);
      this.operation.notice.set('Pago registrado.');
      await this.loadDetails();
    });
  }

  protected setOverride(event: SubmitEvent): void {
    const data = formData(event);
    void this.operation.run(async () => {
      const billing = await this.api.setOverride(
        this.selectedClient(),
        data.get('mode') as OverdueOverride,
      );
      this.details.update((details) => details && { ...details, billing });
      this.operation.notice.set('Restricciones actualizadas.');
    });
  }

  protected setNutrition(enabled: boolean): void {
    void this.operation.run(async () => {
      const nutrition = await this.api.setNutrition(this.selectedClient(), enabled);
      this.details.update((details) => details && { ...details, nutrition });
      this.operation.notice.set('Acceso a nutrición actualizado.');
    });
  }

  protected review(id: number, approved: boolean): void {
    void this.operation.run(async () => {
      const request = await this.api.reviewChange(id, approved);
      this.requests.update((items) => items.map((item) => (item.id === id ? request : item)));
      this.operation.notice.set(approved ? 'Solicitud aprobada.' : 'Solicitud rechazada.');
      if (approved && this.selectedClient() === request.clientId) await this.loadDetails();
    });
  }

  protected setClosure(branch: Branch): void {
    void this.operation.run(async () => {
      const changed = await this.api.setClosure(branch.id, !branch.exceptionallyClosed);
      this.branches.update((items) =>
        items.map((item) => (item.id === changed.id ? changed : item)),
      );
      this.operation.notice.set(
        changed.exceptionallyClosed
          ? 'Cierre excepcional aplicado.'
          : 'Horario habitual restablecido.',
      );
    });
  }

  protected createClient(event: SubmitEvent): void {
    const data = formData(event);
    const form = event.currentTarget as HTMLFormElement;
    void this.operation.run(async () => {
      const client = await this.api.createClient(registration(data));
      this.clients.update((clients) => [...clients, client]);
      form.reset();
      this.operation.notice.set('Cliente registrado.');
    });
  }

  protected createStaff(event: SubmitEvent): void {
    const data = formData(event);
    const form = event.currentTarget as HTMLFormElement;
    void this.operation.run(async () => {
      const { firstName, lastName } = person(data);
      const login = credentials(data);
      if (!login.password.trim() || login.password.length < 12)
        throw new Error('Usa al menos 12 caracteres para la contraseña.');
      await this.api.createStaff({
        firstName,
        lastName,
        ...login,
        role: data.get('role') as StaffRole,
        branchId: Number(data.get('branchId')),
      });
      form.reset();
      this.operation.notice.set('Cuenta del personal creada.');
    });
  }

  protected checkStatus(): void {
    void this.serviceCheck.run(async () => {
      const { available } = await this.api.status();
      if (!available) throw new Error('El servicio no está disponible.');
      this.serviceCheck.notice.set(
        this.api.useMock ? 'Demo disponible.' : 'API y base de datos disponibles.',
      );
    });
  }
}
