import { Component, computed, inject, signal } from '@angular/core';
import { addDays, branchClock, today } from './core/dates';
import { formData, person, readText } from './core/form-data';
import { GymApi, Operation } from './core/gym-api';
import {
  formatAmount,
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
  Profile,
  RequestType,
  Reservation,
  Routine,
  Slot,
} from './core/models';

@Component({
  host: { class: 'brand-page vida-page' },
  templateUrl: './portal.html',
})
export class Portal {
  private readonly api = inject(GymApi);
  protected readonly loadOperation = new Operation();
  protected readonly saveOperation = new Operation();
  protected readonly slotsOperation = new Operation();
  protected readonly today = today();
  protected readonly bookingDate = signal(addDays(this.today, 1));
  protected readonly selectedBranch = signal(0);
  protected readonly selectedSlot = signal('');
  protected readonly slots = signal<Slot[]>([]);
  protected readonly profile = signal<Profile | null>(null);
  protected readonly billing = signal<Billing | null>(null);
  protected readonly branches = signal<Branch[]>([]);
  protected readonly packages = signal<MembershipPackage[]>([]);
  protected readonly reservations = signal<Reservation[]>([]);
  protected readonly changes = signal<ChangeRequest[]>([]);
  protected readonly routines = signal<Routine[]>([]);
  protected readonly exercises = signal<Exercise[]>([]);
  protected readonly plans = signal<NutritionPlan[] | null>(null);
  protected readonly measurements = signal<Measurement[]>([]);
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
  protected readonly formatAmount = formatAmount;
  protected readonly latestBirthDate = addDays(this.today, -1);

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    await this.loadOperation.run(async () => {
      const [profile, billing, branches, packages, reservations, changes, nutrition, exercises] =
        await Promise.all([
          this.api.profile(),
          this.api.billing(),
          this.api.branches(),
          this.api.packages(),
          this.api.reservations(),
          this.api.changeRequests(),
          this.api.ownNutrition(),
          this.api.exercises(),
        ]);
      const [routines, measurements, plans] = await Promise.all([
        this.api.routines(profile.id),
        this.api.measurements(profile.id),
        nutrition.enabled ? this.api.nutritionPlans(profile.id) : Promise.resolve(null),
      ]);
      this.billing.set(billing);
      this.branches.set(branches);
      this.packages.set(packages);
      this.reservations.set(reservations);
      this.changes.set(changes);
      this.routines.set(routines);
      this.routineDay.set(routines[0]?.exercises[0]?.isoDayOfWeek ?? 1);
      this.exercises.set(exercises);
      this.measurements.set(measurements);
      this.plans.set(plans);
      this.selectedBranch.set(profile.branchId ?? branches[0]?.id ?? 0);
      this.profile.set(profile);
      if (this.selectedBranch() && !billing.restricted) await this.loadSlots();
    });
  }

  protected loadSlots(): Promise<void> {
    return this.slotsOperation.run(async () => {
      this.selectedSlot.set('');
      this.slots.set([]);
      const date = this.bookingDate();
      const week = await this.api.slots(this.selectedBranch(), date);
      this.slots.set(week.slots.filter((slot) => slot.date === date));
    });
  }

  protected setBranch(id: string): void {
    this.selectedBranch.set(Number(id));
    void this.loadSlots();
  }

  protected setDate(date: string): void {
    if (!date || date < this.today) return;
    this.bookingDate.set(date);
    void this.loadSlots();
  }

  protected branchName(id: number | null): string {
    return this.branches().find((branch) => branch.id === id)?.name ?? 'Sin sede';
  }

  protected packageName(id: number): string {
    return this.packages().find((plan) => plan.id === id)?.name ?? 'Membresía';
  }

  protected exerciseName(id: number): string {
    return this.exercises().find((item) => item.id === id)?.name ?? 'Ejercicio';
  }

  protected updateProfile(event: SubmitEvent): void {
    const data = formData(event);
    void this.saveOperation.run(async () => {
      this.profile.set(await this.api.updateProfile(person(data)));
      this.saveOperation.notice.set('Perfil actualizado.');
    });
  }

  protected book(event: SubmitEvent): void {
    const data = formData(event);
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
      this.saveOperation.notice.set('Reserva confirmada.');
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
    void this.saveOperation.run(async () => {
      await this.api.cancelReservation(id);
      this.reservations.update((items) =>
        items.map((item) => (item.id === id ? { ...item, status: 'CANCELLED' } : item)),
      );
      if (!this.billing()?.restricted) await this.loadSlots();
      this.saveOperation.notice.set('Reserva cancelada.');
    });
  }

  protected submitChange(event: SubmitEvent): void {
    const data = formData(event);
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
      this.saveOperation.notice.set('Solicitud enviada a administración.');
    });
  }
}
