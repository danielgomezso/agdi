import { ClientSearch, matchesClient } from '../../shared/components/client-search';
import { TranslationService } from '../../core/i18n/translation.service';
import { OperationFeedback } from '../../shared/components/operation-feedback';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { addDays, branchTimestamp, isoWeekday, today } from '../../shared/utils/dates';
import { credentials, formData, person, registration } from '../../shared/utils/form-data';
import { GymApi, Operation } from '../../core/services/gym-api';
import { defaultHeroImages, heroSlides, heroImageSource } from '../../core/models/landing-design';
import {
  coveredThisMonth,
  membershipLabels,
  paymentLabels,
  paymentMethods,
  requestLabels,
  requestTitle,
  weekdays,
} from '../../core/i18n/labels';
import {
  Billing,
  Branch,
  BranchInput,
  ChangeRequest,
  MembershipPackage,
  MembershipSummary,
  MonthlyReport,
  NutritionAccess,
  OverdueOverride,
  PaymentMethod,
  Profile,
  Schedule,
  StaffAccount,
  StaffRole,
  StaffAttendanceReport,
} from '../../core/models/models';
import { RegistrationFields } from '../../shared/components/registration-fields';

const modules = [
  { id: 'billing', label: 'Pagos y morosidad' },
  { id: 'requests', label: 'Solicitudes y nutrición' },
  { id: 'reports', label: 'Reportes y estadísticas' },
  { id: 'landing', label: 'Editor de la landing' },
  { id: 'staff', label: 'Personal y sedes' },
] as const;

const landingFields = [
  { key: 'hero_title', label: 'Eslogan' },
  { key: 'hero_description', label: 'Bienvenida' },
  { key: 'hero_images', label: 'Fotos del carrusel' },
  { key: 'about_title', label: 'Título de la historia' },
  { key: 'about_description', label: 'Historia' },
  { key: 'mission', label: 'Misión' },
  { key: 'vision', label: 'Visión' },
  { key: 'values', label: 'Valores' },
  { key: 'contact_email', label: 'Correo de contacto', type: 'email' },
  { key: 'instagram_url', label: 'Enlace de Instagram', type: 'url' },
  { key: 'facebook_url', label: 'Enlace de Facebook', type: 'url' },
] as const satisfies readonly { key: string; label: string; type?: string }[];

const landingDesignDefaults: Record<string, string> = {
  hero_images: defaultHeroImages,
};

function field(data: FormData, name: string): string {
  return String(data.get(name) ?? '').trim();
}

function timeMinutes(value: string): number {
  const [hours, minutes] = value.split(':').map(Number);
  return hours * 60 + minutes;
}

@Component({
  imports: [ClientSearch, OperationFeedback, NgTemplateOutlet, RegistrationFields],
  host: { class: 'brand-page agdi-page' },
  templateUrl: './administration.html',
  styleUrl: './administration.scss',
})
export class Administration {
  protected readonly language = inject(TranslationService);
  private readonly api = inject(GymApi);
  protected readonly modules = modules;
  protected readonly activeModule = signal<(typeof modules)[number]['id']>('billing');
  protected readonly memberships = signal<MembershipSummary[]>([]);
  protected readonly overdueOnly = signal(false);
  protected readonly billingQuery = signal('');
  protected readonly nutritionQuery = signal('');
  protected readonly requestQuery = signal('');
  protected readonly nutritionClients = computed(() => this.matchingClients(this.nutritionQuery()));
  protected readonly filteredRequests = computed(() => {
    if (!this.requestQuery().trim()) return this.requests();
    const ids = new Set(this.matchingClients(this.requestQuery()).map((client) => client.id));
    return this.requests().filter((request) => ids.has(request.clientId));
  });

  private matchingClients(query: string): Profile[] {
    return this.clients().filter((client) =>
      matchesClient(client, client.branchId ? this.branchLabel(client.branchId) : '', query),
    );
  }

  protected readonly visibleClients = computed(() => {
    const overdue = new Set(
      this.memberships()
        .filter((item) => item.status === 'OVERDUE')
        .map((item) => item.clientId),
    );
    return this.matchingClients(this.billingQuery()).filter(
      (item) => !this.overdueOnly() || overdue.has(item.id),
    );
  });
  protected readonly globalNutrition = signal(false);
  protected readonly staff = signal<StaffAccount[]>([]);
  protected readonly weekdays = weekdays;
  protected readonly branchEditor = signal<Branch | 'new' | null>(null);
  protected readonly schedules = signal<Schedule[]>([]);
  protected readonly landingFields: readonly { key: string; label: string; type?: string }[] =
    landingFields;
  protected readonly landingEntries = signal<Record<string, string>>({});
  protected readonly slideRows = signal<{ source: string; description: string }[]>([]);
  protected readonly heroImageSource = heroImageSource;
  protected readonly team = signal<string[][]>([]);
  protected readonly reportOperation = new Operation();
  protected readonly month = signal(today().slice(0, 7));
  protected readonly currentMonth = this.month();
  protected readonly report = signal<MonthlyReport | null>(null);
  protected readonly reportBranch = signal(0);
  protected readonly activeByBranch = computed(() =>
    this.branches().map((branch) => ({
      branch,
      active:
        this.report()?.memberships.filter(
          (item) => item.branchId === branch.id && item.status === 'ACTIVE',
        ).length ?? 0,
    })),
  );
  protected readonly overdueRate = computed(() => {
    const memberships =
      this.report()?.memberships.filter((item) => item.status !== 'INACTIVE') ?? [];
    return this.percentage(
      memberships.filter((item) => item.status === 'OVERDUE').length,
      memberships.length,
    );
  });
  protected readonly incomeRows = computed(() => Object.entries(this.report()?.income ?? {}));
  protected readonly occupancy = computed(() => {
    const report = this.report();
    if (!report) return [];
    const branchId = this.reportBranch();
    const month = this.month();
    const hours = new Map<string, { booked: number; capacity: number }>();
    for (const booking of report.occupied) {
      if (branchId && booking.branchId !== branchId) continue;
      const time = booking.startsAt.slice(0, 5);
      const row = hours.get(time) ?? { booked: 0, capacity: 0 };
      row.booked++;
      hours.set(time, row);
    }
    for (const branch of this.branches()) {
      if (branchId && branch.id !== branchId) continue;
      for (let date = `${month}-01`; date.startsWith(month); date = addDays(date, 1)) {
        for (const shift of branch.schedules.filter(
          (item) => item.isoDayOfWeek === isoWeekday(date),
        )) {
          const end = timeMinutes(shift.closesAt);
          for (let minute = timeMinutes(shift.opensAt); minute + 60 <= end; minute += 60) {
            const time = [Math.floor(minute / 60), minute % 60]
              .map((part) => String(part).padStart(2, '0'))
              .join(':');
            const row = hours.get(time) ?? { booked: 0, capacity: 0 };
            row.capacity += branch.slotCapacity;
            hours.set(time, row);
          }
        }
      }
    }
    return [...hours.entries()].sort(([left], [right]) => left.localeCompare(right));
  });
  protected readonly loadOperation = new Operation();
  protected readonly billingOperation = new Operation();
  protected readonly operation = new Operation();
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
  protected readonly membershipLabels = membershipLabels;
  protected readonly paymentLabels = paymentLabels;
  protected readonly requestTitle = requestTitle;
  protected readonly requestLabels = requestLabels;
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
      const [
        profile,
        clients,
        branches,
        packages,
        requests,
        memberships,
        nutrition,
        staff,
        entries,
      ] = await Promise.all([
        this.api.profile(),
        this.api.clients(),
        this.api.branches(),
        this.api.packages(),
        this.api.changeRequests(true),
        this.api.memberships(),
        this.api.globalNutrition(),
        this.api.staff(),
        this.api.landingEntries(),
      ]);
      this.profile.set(profile);
      this.clients.set(clients);
      this.branches.set(branches);
      this.packages.set(packages);
      this.requests.set(requests);
      this.memberships.set(memberships);
      this.globalNutrition.set(nutrition.enabled);
      this.staff.set(staff);
      this.landingEntries.set({
        ...landingDesignDefaults,
        ...Object.fromEntries(entries.map(({ key, value }) => [key, value])),
      });
      this.slideRows.set(heroSlides(this.landingEntries()['hero_images']));
      this.team.set(
        (this.landingEntries()['team'] ?? '')
          .split(/[;\n]/)
          .filter(Boolean)
          .map((row) => {
            const [name = '', position = '', description = ''] = row.split('|');
            return [name, position, description];
          }),
      );
    });
  }

  protected openModule(id: (typeof modules)[number]['id']): void {
    if (id !== this.activeModule()) {
      this.operation.clear();
      this.billingOperation.clear();
      this.reportOperation.clear();
      this.attendanceOperation.clear();
      this.loadOperation.clear();
      this.selectClient('0');
      this.activeModule.set(id);
    }
    if (id === 'reports') this.loadReport();
  }

  protected filterClients(query: string, billing: boolean): void {
    (billing ? this.billingQuery : this.nutritionQuery).set(query);
    const visible = billing ? this.visibleClients() : this.nutritionClients();
    if (this.selectedClient() && !visible.some((client) => client.id === this.selectedClient()))
      this.selectClient('0');
  }

  protected setOverdueFilter(value: boolean): void {
    this.overdueOnly.set(value);
    if (!this.visibleClients().some((item) => item.id === this.selectedClient()))
      this.selectClient('0');
  }

  protected branchLabel(id: number): string {
    return (
      this.branches().find((branch) => branch.id === id)?.name ?? this.language.text('Sede {0}', id)
    );
  }

  protected clientBranch(): string {
    const id = this.clients().find((item) => item.id === this.selectedClient())?.branchId;
    return this.branches().find((item) => item.id === id)?.name ?? 'Sin sede';
  }

  protected packageName(id: number): string {
    return (
      this.packages().find((item) => item.id === id)?.name ?? this.language.text('Paquete {0}', id)
    );
  }

  protected methodName(method: PaymentMethod): string {
    return this.paymentMethods.find((item) => item.value === method)?.label ?? method;
  }

  protected percentage(numerator: number, denominator: number): string {
    return denominator
      ? (numerator / denominator).toLocaleString(this.language.locale(), {
          style: 'percent',
          maximumFractionDigits: 1,
        })
      : '—';
  }

  protected loadReport(event?: SubmitEvent): void {
    const month = event ? field(formData(event), 'month') : this.month();
    void this.reportOperation.run(async () => {
      this.month.set(month);
      this.report.set(null);
      this.report.set(await this.api.monthlyReport(month));
    });
  }

  protected toggleGlobalNutrition(enabled: boolean): void {
    void this.operation.run(async () => {
      const flag = await this.api.globalNutrition(enabled);
      this.globalNutrition.set(flag.enabled);
      this.operation.showNotice('Disponibilidad global de nutrición actualizada.');
      await this.loadDetails();
    });
  }

  protected addSlide(): void {
    this.slideRows.update((rows) => [...rows, { source: '', description: '' }]);
  }

  protected removeSlide(index: number): void {
    this.slideRows.update((rows) => rows.filter((_, position) => position !== index));
  }

  protected moveSlide(index: number, offset: number): void {
    this.slideRows.update((rows) => {
      const ordered = [...rows];
      ordered.splice(index + offset, 0, ...ordered.splice(index, 1));
      return ordered;
    });
  }

  protected saveLanding(event: SubmitEvent): void {
    const data = formData(event);
    const entries = Object.fromEntries(
      this.landingFields.map(({ key }) => [key, field(data, key)]),
    );
    void this.operation.run(async () => {
      const slides = this.slideRows();
      if (slides.length < 2 || slides.some((slide) => !heroImageSource(slide.source))) {
        throw new Error('Incluye al menos dos imágenes con una URL HTTPS o una ruta local válida.');
      }
      entries['hero_images'] = slides
        .map((slide) => [slide.source.trim(), slide.description.trim()].filter(Boolean).join(' | '))
        .join('\n');
      if (entries['hero_images'].length > 2000) {
        throw new Error('Las rutas y los textos del carrusel superan los 2000 caracteres.');
      }
      await this.api.saveLanding(entries);
      this.landingEntries.update((current) => ({ ...current, ...entries }));
      this.operation.showNotice('Contenido publicado en la landing.');
    });
  }

  protected editTeam(index: number, part: number, value: string): void {
    this.team.update((rows) =>
      rows.map((row, position) =>
        position === index ? row.map((item, column) => (column === part ? value : item)) : row,
      ),
    );
  }

  protected removeTeam(index: number): void {
    this.team.update((rows) => rows.filter((_, position) => position !== index));
  }

  protected saveTeam(event: SubmitEvent): void {
    formData(event);
    void this.operation.run(async () => {
      const rows = this.team().map((row) => row.map((value) => value.trim()));
      if (rows.some((row) => row.some((value) => !value || /[;|\n]/.test(value))))
        throw new Error(
          'Completa cada ficha. Evita los saltos de línea, punto y coma y barras verticales.',
        );
      const team = rows.map((row) => row.join('|')).join(';');
      if (team.length > 2000) throw new Error('Las fichas del equipo superan los 2000 caracteres.');
      await this.api.saveLanding({ team });
      this.operation.showNotice('Fichas del equipo publicadas.');
    });
  }

  protected savePackage(event: SubmitEvent, id: number): void {
    const data = formData(event);
    void this.operation.run(async () => {
      const plan = await this.api.savePackage(id, {
        name: field(data, 'name'),
        description: field(data, 'description'),
        durationDays: Number(data.get('durationDays')),
        price: Number(data.get('price')),
      });
      this.packages.update((items) => items.map((item) => (item.id === id ? plan : item)));
      this.operation.showNotice('Paquete actualizado.');
    });
  }

  protected editBranch(branch: Branch | 'new' | null): void {
    this.branchEditor.set(branch);
    this.schedules.set(
      branch && branch !== 'new'
        ? branch.schedules
        : [{ isoDayOfWeek: 1, opensAt: '06:00', closesAt: '21:00' }],
    );
  }

  protected addSchedule(): void {
    this.schedules.update((rows) => [
      ...rows,
      { isoDayOfWeek: 1, opensAt: '06:00', closesAt: '21:00' },
    ]);
  }

  protected removeSchedule(index: number, form: HTMLFormElement): void {
    const data = new FormData(form);
    this.schedules.set(this.scheduleData(data).filter((_, position) => position !== index));
  }

  private scheduleData(data: FormData): Schedule[] {
    return data.getAll('day').map((day, index) => ({
      isoDayOfWeek: Number(day),
      opensAt: String(data.getAll('opensAt')[index]),
      closesAt: String(data.getAll('closesAt')[index]),
    }));
  }

  protected saveBranch(event: SubmitEvent, id?: number): void {
    const data = formData(event);
    const input: BranchInput = {
      name: field(data, 'name'),
      address: field(data, 'address'),
      phone: field(data, 'phone'),
      timeZone: field(data, 'timeZone'),
      mapsUrl: field(data, 'mapsUrl'),
      exceptionallyClosed: data.has('exceptionallyClosed'),
      availability: {
        slotCapacity: Number(data.get('slotCapacity')),
        schedules: this.scheduleData(data),
      },
    };
    void this.operation.run(async () => {
      const branch = await this.api.saveBranch(input, id);
      this.branches.update((items) =>
        id ? items.map((item) => (item.id === id ? branch : item)) : [...items, branch],
      );
      this.editBranch(null);
      this.operation.showNotice('Sede guardada.');
    });
  }

  protected removeBranch(branch: Branch): void {
    if (!window.confirm(this.language.text('Eliminar la sede «{0}»?', branch.name))) return;
    void this.operation.run(async () => {
      await this.api.deleteBranch(branch.id);
      this.branches.update((items) => items.filter((item) => item.id !== branch.id));
      if (this.reportBranch() === branch.id) this.reportBranch.set(0);
      this.editBranch(null);
      this.operation.showNotice('Sede eliminada.');
    });
  }

  private selectedStaffBranches(data: FormData): number[] {
    const branchIds = data.getAll('branchIds').map(Number);
    if (!branchIds.length) throw new Error('Selecciona al menos una sede.');
    return branchIds;
  }

  protected saveStaff(event: SubmitEvent, id: number): void {
    const data = formData(event);
    void this.operation.run(async () => {
      const staff = await this.api.updateStaff(
        id,
        this.selectedStaffBranches(data),
        data.has('enabled'),
      );
      this.staff.update((items) => items.map((item) => (item.id === id ? staff : item)));
      this.operation.showNotice('Cuenta y asignación actualizadas.');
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
    return staff ? `${staff.firstName} ${staff.lastName}` : this.language.text('Personal {0}', id);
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
    this.operation.clear();
    this.billingOperation.clear();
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
      if (this.selectedClient() === id) this.details.set({ billing, nutrition });
    });
  }

  protected recordPayment(event: SubmitEvent): void {
    const data = formData(event);
    void this.operation.run(async () => {
      const id = this.selectedClient();
      await this.api.recordPayment(id, data.get('method') as PaymentMethod);
      this.operation.showNotice('Pago registrado.');
      this.memberships.update((items) =>
        items.map((item) =>
          item.clientId === id && item.status !== 'SUSPENDED'
            ? { ...item, status: 'ACTIVE' }
            : item,
        ),
      );
      if (this.overdueOnly()) this.selectedClient.set(0);
      await this.loadDetails();
    });
  }

  protected setOverride(mode: OverdueOverride): void {
    void this.operation.run(async () => {
      const billing = await this.api.setOverride(this.selectedClient(), mode);
      this.details.update((details) => details && { ...details, billing });
      this.memberships.update((items) =>
        items.map((item) =>
          item.clientId === billing.clientId ? { ...item, status: billing.status } : item,
        ),
      );
      if (
        this.activeModule() === 'billing' &&
        !this.visibleClients().some((client) => client.id === billing.clientId)
      )
        this.selectClient('0');
      this.operation.showNotice('Restricciones actualizadas.');
    });
  }

  protected setNutrition(enabled: boolean | null): void {
    void this.operation.run(async () => {
      const nutrition = await this.api.setNutrition(this.selectedClient(), enabled);
      this.details.update((details) => details && { ...details, nutrition });
      this.operation.showNotice('Acceso a nutrición actualizado.');
    });
  }

  protected review(id: number, approved: boolean): void {
    void this.operation.run(async () => {
      const request = await this.api.reviewChange(id, approved);
      this.requests.update((items) => items.map((item) => (item.id === id ? request : item)));
      this.operation.showNotice(approved ? 'Solicitud aprobada.' : 'Solicitud rechazada.');
      if (approved) {
        const [clients, memberships] = await Promise.all([
          this.api.clients(),
          this.api.memberships(),
        ]);
        this.clients.set(clients);
        this.memberships.set(memberships);
        if (this.selectedClient() === request.clientId) await this.loadDetails();
      }
    });
  }

  protected setClosure(branch: Branch): void {
    void this.operation.run(async () => {
      const changed = await this.api.setClosure(branch.id, !branch.exceptionallyClosed);
      this.branches.update((items) =>
        items.map((item) => (item.id === changed.id ? changed : item)),
      );
      this.operation.showNotice(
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
      this.memberships.set(await this.api.memberships());
      form.reset();
      this.operation.showNotice('Cliente registrado.');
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
      const role = data.get('role') as StaffRole;
      const staff = await this.api.createStaff({
        firstName,
        lastName,
        ...login,
        role,
        branchIds: this.selectedStaffBranches(data),
      });
      this.staff.update((items) => [...items, { ...staff, role, enabled: true }]);
      form.reset();
      this.operation.showNotice('Cuenta del personal creada.');
    });
  }
}
