import { TranslationService } from './core/translation.service';
import { OperationFeedback } from './core/operation-feedback';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { BranchStatus } from './core/branch-status';
import { addDays, branchClock, isoWeekday, today } from './core/dates';
import { formData, person, readText } from './core/form-data';
import { GymApi, Operation } from './core/gym-api';
import {
  membershipLabels,
  paymentLabels,
  requestLabels,
  requestTitle,
  reservationLabels,
  weekdays,
} from './core/labels';
import {
  Billing,
  Branch,
  ChangeRequest,
  Exercise,
  Measurement,
  MembershipPackage,
  NutritionPlan,
  PersonalRoutineDay,
  Profile,
  RequestType,
  Reservation,
  Routine,
  Slot,
  TrainingRule,
} from './core/models';

const portalViews = [
  { id: 'branch', label: 'Mi Sede y Cupos' },
  { id: 'routines', label: 'Mis Rutinas' },
  { id: 'membership', label: 'Mi Ficha y Suscripción' },
  { id: 'nutrition', label: 'Mi Nutrición' },
] as const;

@Component({
  imports: [OperationFeedback, RouterLink],
  providers: [BranchStatus],
  host: { class: 'brand-page vida-page' },
  templateUrl: './portal.html',
  styleUrl: './portal.scss',
})
export class Portal {
  protected readonly language = inject(TranslationService);
  private readonly api = inject(GymApi);
  private readonly query = toSignal(inject(ActivatedRoute).queryParamMap, { requireSync: true });
  protected readonly views = portalViews;
  protected readonly activeView = computed(() => {
    const view = this.query().get('view');
    return this.views.find(({ id }) => id === view)?.id ?? 'branch';
  });
  protected readonly branchStatus = inject(BranchStatus);
  protected readonly loadOperation = new Operation();
  protected readonly saveOperation = new Operation();
  protected readonly slotsOperation = new Operation();
  protected readonly clientName = signal('');
  protected readonly membershipFeedback = new Operation();
  protected readonly today = today();
  protected readonly bookingDate = signal(this.today);
  protected readonly selectedBranch = signal(0);
  protected readonly selectedSlot = signal('');
  private readonly weekSlots = signal<Slot[]>([]);
  protected readonly weekStart = computed(() =>
    addDays(this.bookingDate(), 1 - isoWeekday(this.bookingDate())),
  );
  protected readonly calendarDays = computed(() =>
    weekdays.map((label, index) => {
      const date = addDays(this.weekStart(), index);
      const count = this.weekSlots().filter(
        (slot) => slot.date === date && slot.remaining > 0,
      ).length;
      return { label, date, count };
    }),
  );
  protected readonly slots = computed(() =>
    this.weekSlots().filter((slot) => slot.date === this.bookingDate()),
  );
  protected readonly profile = signal<Profile | null>(null);
  protected readonly billing = signal<Billing | null>(null);
  protected readonly branches = signal<Branch[]>([]);
  protected readonly homeBranch = computed(() =>
    this.branches().find((branch) => branch.id === this.profile()?.branchId),
  );
  protected readonly overdue = computed(() => this.billing()?.status === 'OVERDUE');
  protected readonly accountRestricted = computed(
    () => this.overdue() || Boolean(this.billing()?.restricted),
  );
  protected readonly packages = signal<MembershipPackage[]>([]);
  protected readonly reservations = signal<Reservation[]>([]);
  protected readonly changes = signal<ChangeRequest[]>([]);
  protected readonly routines = signal<Routine[]>([]);
  protected readonly exercises = signal<Exercise[]>([]);
  protected readonly rules = signal<TrainingRule[]>([]);
  protected readonly personalRoutine = signal<PersonalRoutineDay[]>([]);
  protected readonly routineTab = signal<'assigned' | 'personal'>('assigned');
  protected readonly assignments = computed(() =>
    this.routines().map((routine) => ({
      ...routine,
      exercises: routine.exercises.filter((item) => item.isoDayOfWeek === this.routineDay()),
    })),
  );
  protected readonly personalDrafts = signal<Record<number, string>>({});
  protected readonly personalText = computed(
    () =>
      this.personalDrafts()[this.routineDay()] ??
      this.personalRoutine().find((item) => item.isoDayOfWeek === this.routineDay())?.exercises ??
      '',
  );
  protected readonly plans = signal<NutritionPlan[] | null>(null);
  protected readonly measurements = signal<Measurement[]>([]);
  protected readonly weightSeries = computed(() =>
    this.measurements().map((item) => ({
      date: item.measuredOn,
      value: item.weightKg,
    })),
  );
  protected readonly muscleSeries = computed(() =>
    this.measurements().flatMap((item) => {
      const value =
        item.musclePercent ??
        (item.muscleMassKg === null || item.weightKg <= 0
          ? null
          : Math.round((item.muscleMassKg / item.weightKg) * 1000) / 10);
      return value === null ? [] : [{ date: item.measuredOn, value }];
    }),
  );
  protected readonly weightScale = computed(() =>
    Math.max(1, ...this.weightSeries().map((item) => item.value)),
  );
  protected readonly requestType = signal<RequestType>('BRANCH');
  protected readonly requestTargets = computed(() =>
    this.requestType() === 'BRANCH'
      ? this.branches().filter((branch) => branch.id !== this.profile()?.branchId)
      : this.packages().filter((plan) => plan.id !== this.billing()?.packageId),
  );
  protected readonly routineDay = signal(2);
  protected readonly weekdays = weekdays;
  protected readonly membershipLabels = membershipLabels;
  protected readonly reservationLabels = reservationLabels;
  protected readonly paymentLabels = paymentLabels;
  protected readonly requestLabels = requestLabels;
  protected readonly requestTitle = requestTitle;
  protected readonly latestBirthDate = addDays(this.today, -1);

  constructor() {
    let previousView = this.activeView();
    effect(() => {
      const view = this.activeView();
      if (previousView !== view) {
        this.clearFeedback();
        previousView = view;
      }
    });
    void this.api.landing().catch(() => undefined);
    void this.load();
  }

  protected async load(): Promise<void> {
    await this.loadOperation.run(async () => {
      const [profile, billing] = await Promise.all([this.api.profile(), this.api.billing()]);
      this.billing.set(billing);
      const overdue = this.overdue();
      this.clientName.set(profile.firstName);
      const [branches, packages, reservations, changes, nutrition, exercises] = await Promise.all([
        this.api.branches(),
        this.api.packages(),
        overdue ? [] : this.api.reservations(),
        overdue ? [] : this.api.changeRequests(),
        overdue ? { enabled: false } : this.api.ownNutrition(),
        overdue ? [] : this.api.exercises(),
      ]);
      const [routines, measurements, plans, personalRoutine, rules] = await Promise.all([
        overdue ? [] : this.api.routines(profile.id),
        overdue ? [] : this.api.measurements(profile.id),
        nutrition.enabled ? this.api.nutritionPlans(profile.id) : Promise.resolve(null),
        overdue ? [] : this.api.personalRoutine(),
        overdue ? [] : this.api.trainingRules(),
      ]);
      this.membershipFeedback.clear();
      if (billing.restricted && billing.status !== 'OVERDUE') {
        this.membershipFeedback.showNotice(
          'Tu cuenta tiene restricciones. Contacta a administración para revisar tu membresía.',
          'warning',
        );
      }
      this.branches.set(branches);
      this.packages.set(packages);
      this.reservations.set(reservations);
      this.changes.set(changes);
      this.routines.set(routines);
      this.routineDay.set(routines[0]?.exercises[0]?.isoDayOfWeek ?? 1);
      this.exercises.set(exercises);
      this.measurements.set(
        [...measurements].sort((first, second) =>
          first.measuredOn.localeCompare(second.measuredOn),
        ),
      );
      this.personalRoutine.set(personalRoutine);
      this.rules.set(rules);
      this.plans.set(plans);
      this.selectedBranch.set(profile.branchId ?? branches[0]?.id ?? 0);
      this.profile.set(profile);
      if (this.selectedBranch() && !this.accountRestricted()) await this.loadSlots();
    });
  }

  protected loadSlots(): Promise<void> {
    if (!this.selectedBranch() || this.accountRestricted()) return Promise.resolve();
    return this.slotsOperation.run(async () => {
      this.selectedSlot.set('');
      this.weekSlots.set([]);
      const date = this.bookingDate();
      const week = await this.api.slots(this.selectedBranch(), date);
      this.weekSlots.set(week.slots);
    });
  }

  protected clearFeedback(): void {
    this.loadOperation.clear();
    this.saveOperation.clear();
    this.slotsOperation.clear();
    this.membershipFeedback.clear();
  }

  protected setBranch(id: string): void {
    this.clearFeedback();
    this.selectedBranch.set(Number(id));
    void this.loadSlots();
  }

  protected setDate(date: string): void {
    if (date < this.today || this.slotsOperation.busy()) return;
    this.bookingDate.set(date);
    this.selectedSlot.set('');
  }

  protected shiftWeek(offset: number): void {
    const start = addDays(this.weekStart(), offset * 7);
    this.setDate(start < this.today ? this.today : start);
    void this.loadSlots();
  }

  protected branchName(id: number | null): string {
    return this.branches().find((branch) => branch.id === id)?.name ?? 'Sin sede';
  }

  protected packageName(id: number): string {
    return this.packages().find((plan) => plan.id === id)?.name ?? 'Membresía';
  }

  protected exercise(id: number): Exercise | undefined {
    return this.exercises().find((item) => item.id === id);
  }

  protected exerciseSteps(instructions: string): string[] {
    return instructions
      .split(/(?:^|\s+)\d+[.)]\s+|\n+/)
      .map((step) => step.trim())
      .filter(Boolean);
  }

  protected editPersonalRoutine(value: string): void {
    this.personalDrafts.update((drafts) => ({ ...drafts, [this.routineDay()]: value }));
  }

  protected savePersonalRoutine(event: SubmitEvent): void {
    const data = formData(event);
    if (this.accountRestricted()) return;
    const day = this.routineDay();
    void this.saveOperation.run(async () => {
      const updated = await this.api.savePersonalRoutine(day, readText(data, 'exercises'));
      this.personalRoutine.update((items) => [
        ...items.filter((item) => item.isoDayOfWeek !== day),
        updated,
      ]);
      this.personalDrafts.update((drafts) => {
        const next = { ...drafts };
        delete next[day];
        return next;
      });
      this.saveOperation.showNotice('Rutina personal guardada.');
    });
  }

  protected updateProfile(event: SubmitEvent): void {
    const data = formData(event);
    if (this.accountRestricted()) return;
    void this.saveOperation.run(async () => {
      this.profile.set(await this.api.updateProfile(person(data)));
      this.saveOperation.showNotice('Perfil actualizado.');
    });
  }

  protected book(event: SubmitEvent): void {
    const data = formData(event);
    if (this.accountRestricted()) return;
    void this.saveOperation.run(async () => {
      const reservation = await this.api.book({
        branchId: this.selectedBranch(),
        date: this.bookingDate(),
        startsAt: readText(data, 'startsAt'),
      });
      this.reservations.update((items) => [
        reservation,
        ...items.filter((item) => item.id !== reservation.id),
      ]);
      await this.loadSlots();
      this.saveOperation.showNotice('Reserva confirmada.');
    });
  }

  protected canCancel(reservation: Reservation): boolean {
    const branch = this.branches().find((item) => item.id === reservation.branchId);
    const now = branchClock(branch?.timeZone);
    return (
      reservation.status === 'BOOKED' &&
      `${reservation.date}T${reservation.startsAt}` > `${now.date}T${now.time}`
    );
  }

  protected cancel(id: number): void {
    if (this.accountRestricted()) return;
    void this.saveOperation.run(async () => {
      await this.api.cancelReservation(id);
      this.reservations.update((items) =>
        items.map((item) => (item.id === id ? { ...item, status: 'CANCELLED' } : item)),
      );
      await this.loadSlots();
      this.saveOperation.showNotice('Reserva cancelada.');
    });
  }

  protected submitChange(event: SubmitEvent): void {
    const data = formData(event);
    if (this.accountRestricted()) return;
    const form = event.currentTarget as HTMLFormElement;
    void this.saveOperation.run(async () => {
      const request = await this.api.submitChange({
        type: this.requestType(),
        targetId: Number(data.get('targetId')),
        details: readText(data, 'details'),
      });
      this.changes.update((items) => [request, ...items]);
      form.reset();
      this.requestType.set('BRANCH');
      this.saveOperation.showNotice('Solicitud enviada a administración.');
    });
  }
}
