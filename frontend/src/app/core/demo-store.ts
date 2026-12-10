import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { addDays, ageOn, branchClock, isoWeekday, today } from './dates';
import {
  createDemoState,
  DemoAccount,
  demoAccounts,
  DemoAccountId,
  demoPassword,
  demoLanding,
  DemoState,
  demoTrainingRules,
} from './demo-data';
import {
  Billing,
  Booking,
  Branch,
  ChangeInput,
  ChangeRequest,
  LoginInput,
  ExerciseInput,
  MeasurementInput,
  NutritionInput,
  OverdueOverride,
  Payment,
  PaymentMethod,
  PersonInput,
  Profile,
  Registration,
  Reservation,
  Role,
  RoutineInput,
  Slot,
  SlotWeek,
  StaffInput,
  StaffShift,
  TrainingRuleInput,
  Token,
} from './models';
import { SessionStore } from './session';

const storageKey = 'agdi.demo.state.v1';

function requireDemo(condition: unknown, message: string): asserts condition {
  if (!condition) throw new Error(message);
}

async function hashPassword(password: string, salt: string): Promise<string> {
  const encoder = new TextEncoder();
  const key = await crypto.subtle.importKey('raw', encoder.encode(password), 'PBKDF2', false, [
    'deriveBits',
  ]);
  const bits = await crypto.subtle.deriveBits(
    { name: 'PBKDF2', hash: 'SHA-256', salt: encoder.encode(salt), iterations: 600_000 },
    key,
    256,
  );
  return Array.from(new Uint8Array(bits), (byte) => byte.toString(16).padStart(2, '0')).join('');
}

function minutes(time: string): number {
  const [hours, remainder] = time.split(':').map(Number);
  return hours * 60 + remainder;
}

function formatTime(total: number): string {
  const pad = (value: number) => String(value).padStart(2, '0');
  return `${pad(Math.floor(total / 60))}:${pad(total % 60)}:00`;
}

function branchDateTime(booking: Booking, branch: Branch): boolean {
  const current = branchClock(branch.timeZone);
  return `${booking.date}T${booking.startsAt}` > `${current.date}T${current.time}`;
}

@Injectable({ providedIn: 'root' })
export class DemoStore {
  private readonly sessions = inject(SessionStore);
  private state = this.restore();

  reset(): void {
    this.save(createDemoState());
  }

  private restore(): DemoState {
    try {
      const saved = sessionStorage.getItem(storageKey);
      if (saved) {
        const candidate = JSON.parse(saved) as DemoState;
        if (Array.isArray(candidate.accounts) && Number.isSafeInteger(candidate.nextId))
          return candidate;
      }
    } catch {
      // Recreate the demo when stored data cannot be read.
    }
    const initial = createDemoState();
    sessionStorage.setItem(storageKey, JSON.stringify(initial));
    return initial;
  }

  private save(state: DemoState): void {
    sessionStorage.setItem(storageKey, JSON.stringify(state));
    this.state = state;
  }

  private mutate<T>(apply: (state: DemoState) => T): T {
    const draft = structuredClone(this.state);
    const result = apply(draft);
    this.save(draft);
    return structuredClone(result);
  }

  private actor(...roles: Role[]): DemoAccount {
    const session = this.sessions.current();
    const actor = this.state.accounts.find(
      (account) => session?.accessToken === `demo-${account.id}`,
    );
    requireDemo(
      actor && actor.role === session?.role && (!roles.length || roles.includes(actor.role)),
      'Tu sesión no tiene acceso a esta operación.',
    );
    return actor;
  }

  private client(id: number, ...allowed: Role[]): DemoAccount {
    const actor = this.actor(...allowed);
    const client = this.state.accounts.find(
      (account) => account.id === id && account.role === 'CLIENT',
    );
    requireDemo(
      client &&
        (actor.role === 'ADMIN' ||
          actor.id === id ||
          (actor.role !== 'CLIENT' && actor.branchId === client.branchId)),
      'No se encontró el cliente.',
    );
    return client;
  }

  private profileView(account: DemoAccount): Profile {
    const { credential, ...profile } = account;
    return { ...profile, age: profile.birthDate ? ageOn(profile.birthDate) : null };
  }

  private token(account: DemoAccount): Token {
    return {
      accessToken: `demo-${account.id}`,
      tokenType: 'Demo',
      expiresIn: 3600,
      role: account.role,
    };
  }

  async login(input: LoginInput): Promise<Token> {
    const account = this.state.accounts.find(
      (profile) => profile.email === input.email.trim().toLowerCase(),
    );
    requireDemo(account, 'Correo o contraseña incorrectos.');
    const credential = account.credential;
    const valid = credential
      ? (await hashPassword(input.password, credential.salt)) === credential.hash
      : input.password === demoPassword;
    requireDemo(
      valid &&
        this.state.accounts.some(
          (profile) => profile.id === account.id && profile.credential === credential,
        ),
      'Correo o contraseña incorrectos.',
    );
    return this.token(account);
  }

  quickLogin(id: DemoAccountId): Token {
    const account = this.state.accounts.find((profile) => profile.id === id);
    requireDemo(
      account && demoAccounts.some((profile) => profile.id === id),
      'Acceso rápido no disponible.',
    );
    return this.token(account);
  }

  async register(input: Registration): Promise<Token> {
    return this.token(await this.addAccount(input, 'CLIENT'));
  }

  async createClient(input: Registration): Promise<Profile> {
    this.actor('ADMIN');
    return this.profileView(await this.addAccount(input, 'CLIENT'));
  }

  async createStaff(input: StaffInput): Promise<Profile> {
    this.actor('ADMIN');
    return this.profileView(await this.addAccount(input, input.role));
  }

  private async addAccount(input: Registration | StaffInput, role: Role): Promise<DemoAccount> {
    const session = this.sessions.current();
    const initial = this.state;
    requireDemo(
      input.firstName.trim() && input.lastName.trim(),
      'Completa el nombre y los apellidos.',
    );
    requireDemo(
      input.password.trim() &&
        input.password.length >= 12 &&
        new TextEncoder().encode(input.password).length <= 72,
      'Usa al menos 12 caracteres y hasta 72 bytes para la contraseña.',
    );
    const salt = crypto.randomUUID();
    const hash = await hashPassword(input.password, salt);
    requireDemo(
      this.sessions.current() === session && this.state === initial,
      'Los datos cambiaron. Inténtalo de nuevo.',
    );
    return this.mutate((state) => {
      const email = input.email.trim().toLowerCase();
      requireDemo(
        !state.accounts.some((account) => account.email === email),
        'Este correo ya está registrado.',
      );
      requireDemo(
        state.branches.some((branch) => branch.id === input.branchId),
        'Selecciona una sede válida.',
      );
      const account: DemoAccount = {
        id: state.nextId++,
        role,
        branchId: input.branchId,
        firstName: input.firstName.trim(),
        lastName: input.lastName.trim(),
        email,
        credential: { salt, hash },
        birthDate: null,
        joinedOn: null,
      };
      if ('birthDate' in input) {
        requireDemo(ageOn(input.birthDate) !== null, 'Introduce una fecha de nacimiento válida.');
        requireDemo(
          state.packages.some((plan) => plan.id === input.packageId),
          'Selecciona un plan válido.',
        );
        account.birthDate = input.birthDate;
        account.joinedOn = today();
        state.memberships.push({
          clientId: account.id,
          packageId: input.packageId,
          override: 'AUTOMATIC',
          nutritionEnabled: false,
          payments: [],
        });
      }
      state.accounts.push(account);
      return account;
    });
  }

  profile(): Profile {
    return this.profileView(this.actor());
  }

  updateProfile(input: PersonInput): Profile {
    const actor = this.actor('CLIENT');
    this.requireCurrentMembership();
    requireDemo(
      input.firstName.trim() && input.lastName.trim(),
      'Completa el nombre y los apellidos.',
    );
    requireDemo(
      actor.joinedOn && ageOn(input.birthDate, actor.joinedOn) !== null,
      'La fecha de nacimiento debe ser anterior al registro.',
    );
    return this.mutate((state) => {
      const account = state.accounts.find((item) => item.id === actor.id)!;
      Object.assign(account, {
        firstName: input.firstName.trim(),
        lastName: input.lastName.trim(),
        birthDate: input.birthDate,
      });
      return this.profileView(account);
    });
  }

  clients(): Profile[] {
    const actor = this.actor('ADMIN', 'TRAINER', 'NUTRITIONIST');
    return this.state.accounts
      .filter(
        (profile) =>
          profile.role === 'CLIENT' &&
          (actor.role === 'ADMIN' || actor.branchId === profile.branchId),
      )
      .map((profile) => this.profileView(profile));
  }

  landing() {
    return { ...demoLanding, ...this.state.landing };
  }

  personalRoutine() {
    const actor = this.actor('CLIENT');
    return this.state.personalRoutines?.[actor.id] ?? [];
  }

  savePersonalRoutine(isoDayOfWeek: number, exercises: string) {
    const actor = this.actor('CLIENT');
    this.requireCurrentMembership();
    requireDemo(
      Number.isInteger(isoDayOfWeek) &&
        isoDayOfWeek >= 1 &&
        isoDayOfWeek <= 7 &&
        exercises.length <= 2000,
      'Revisa el día y el contenido de tu rutina.',
    );
    return this.mutate((state) => {
      const entry = { isoDayOfWeek, exercises: exercises.trim() };
      const days = this.personalRoutine().filter((item) => item.isoDayOfWeek !== isoDayOfWeek);
      if (entry.exercises) days.push(entry);
      (state.personalRoutines ??= {})[actor.id] = days;
      return entry;
    });
  }

  private requireCurrentMembership(): void {
    requireDemo(
      this.billing().status !== 'OVERDUE',
      'Regulariza tu membresía para guardar cambios.',
    );
  }

  packages() {
    return this.state.packages.map((plan) => ({
      ...plan,
      currencyCode: plan.currencyCode ?? 'CRC',
    }));
  }

  branches(): Branch[] {
    return this.state.branches.map((branch) => this.branchView(branch));
  }

  private branchView(branch: Branch): Branch {
    const { date, time } = branchClock(branch.timeZone);
    const open =
      !branch.exceptionallyClosed &&
      branch.schedules.some(
        (schedule) =>
          schedule.isoDayOfWeek === isoWeekday(date) &&
          schedule.opensAt <= time &&
          time < schedule.closesAt,
      );
    return { ...branch, status: open ? 'OPEN' : 'CLOSED' };
  }

  setClosure(id: number, closed: boolean): Branch {
    this.actor('ADMIN');
    return this.mutate((state) => {
      const branch = state.branches.find((item) => item.id === id);
      requireDemo(branch, 'No se encontró la sede.');
      branch.exceptionallyClosed = closed;
      return this.branchView(branch);
    });
  }

  billing(clientId?: number): Billing {
    const actor = this.actor(clientId === undefined ? 'CLIENT' : 'ADMIN');
    const id = clientId ?? actor.id;
    const member = this.state.memberships.find((item) => item.clientId === id);
    requireDemo(member, 'No se encontró la membresía.');
    const date = today();
    const monthStart = `${date.slice(0, 7)}-01`;
    const gracePeriodEndsOn = `${date.slice(0, 7)}-05`;
    const paid = member.payments.some(
      (payment) =>
        payment.status === 'PAID' &&
        (payment.startsOn >= monthStart ||
          payment.endsOn >= gracePeriodEndsOn ||
          payment.endsOn >= date),
    );
    const overdue =
      !paid &&
      (date > gracePeriodEndsOn ||
        member.payments.some(
          (payment) => payment.status === 'OVERDUE' && payment.startsOn === monthStart,
        ));
    return {
      clientId: id,
      packageId: member.packageId,
      status: overdue ? 'OVERDUE' : 'ACTIVE',
      override: member.override,
      restricted: member.override === 'ENFORCED' || (member.override === 'AUTOMATIC' && overdue),
      gracePeriodEndsOn,
      payments: member.payments,
    };
  }

  recordPayment(clientId: number, method: PaymentMethod): Payment {
    const billing = this.billing(clientId);
    const date = today();
    const monthStart = `${date.slice(0, 7)}-01`;
    requireDemo(
      !billing.payments.some(
        (payment) =>
          payment.status === 'PAID' &&
          (payment.startsOn >= monthStart || payment.endsOn >= billing.gracePeriodEndsOn),
      ),
      'Ya hay un pago que cubre este mes.',
    );
    return this.mutate((state) => {
      const member = state.memberships.find((item) => item.clientId === clientId)!;
      const plan = state.packages.find((item) => item.id === member.packageId)!;
      const client = state.accounts.find((item) => item.id === clientId)!;
      const existing = member.payments.find(
        (payment) =>
          payment.startsOn >= monthStart &&
          (payment.status === 'PENDING' || payment.status === 'OVERDUE'),
      );
      const startsOn =
        existing?.startsOn ?? (client.joinedOn! > monthStart ? client.joinedOn! : monthStart);
      const payment: Payment = {
        id: existing?.id ?? state.nextId++,
        packageId: plan.id,
        startsOn,
        endsOn: addDays(startsOn, plan.durationDays - 1),
        dueOn: existing?.dueOn ?? monthStart,
        amountDue: plan.price,
        currencyCode: 'CRC',
        status: 'PAID',
        paidOn: date,
        method,
      };
      member.payments = [payment, ...member.payments.filter((item) => item.id !== payment.id)];
      return payment;
    });
  }

  setOverride(clientId: number, mode: OverdueOverride): Billing {
    this.billing(clientId);
    this.mutate((state) => {
      state.memberships.find((item) => item.clientId === clientId)!.override = mode;
    });
    return this.billing(clientId);
  }

  week(branchId: number, weekOf: string): SlotWeek {
    this.actor('CLIENT', 'ADMIN');
    const branch = this.state.branches.find((item) => item.id === branchId);
    requireDemo(branch, 'No se encontró la sede.');
    const weekStartsOn = addDays(weekOf, 1 - isoWeekday(weekOf));
    const weekEndsOn = addDays(weekStartsOn, 6);
    const slots: Slot[] = [];
    if (!branch.exceptionallyClosed) {
      for (let offset = 0; offset < 7; offset++) {
        const date = addDays(weekStartsOn, offset);
        for (const schedule of branch.schedules.filter(
          (item) => item.isoDayOfWeek === isoWeekday(date),
        )) {
          for (
            let start = minutes(schedule.opensAt);
            start + 60 <= minutes(schedule.closesAt);
            start += 60
          ) {
            const startsAt = formatTime(start);
            if (!branchDateTime({ branchId, date, startsAt }, branch)) continue;
            const occupied = this.state.reservations.filter(
              (item) =>
                item.branchId === branchId &&
                item.date === date &&
                item.startsAt === startsAt &&
                this.occupiesSlot(item),
            ).length;
            slots.push({
              date,
              startsAt,
              endsAt: formatTime(start + 60),
              capacity: branch.slotCapacity,
              remaining: Math.max(0, branch.slotCapacity - occupied),
            });
          }
        }
      }
    }
    return { branchId, weekStartsOn, weekEndsOn, slots };
  }

  private occupiesSlot(item: Reservation): boolean {
    return item.status === 'BOOKED' || item.status === 'ATTENDED';
  }

  reservations(): Reservation[] {
    const actor = this.actor('CLIENT');
    return this.state.reservations
      .filter((item) => item.clientId === actor.id)
      .map(({ clientId, ...reservation }) => reservation)
      .sort((first, second) =>
        `${second.date}${second.startsAt}`.localeCompare(`${first.date}${first.startsAt}`),
      );
  }

  book(input: Booking): Reservation {
    const actor = this.actor('CLIENT');
    requireDemo(!this.billing().restricted, 'Regulariza tu membresía para hacer nuevas reservas.');
    const startsAt = input.startsAt.length === 5 ? `${input.startsAt}:00` : input.startsAt;
    const slot = this.week(input.branchId, input.date).slots.find(
      (item) => item.date === input.date && item.startsAt === startsAt,
    );
    requireDemo(slot && slot.remaining > 0, 'El horario ya no tiene espacio.');
    requireDemo(
      !this.reservations().some(
        (item) =>
          item.date === input.date &&
          this.occupiesSlot(item) &&
          item.startsAt < slot.endsAt &&
          item.endsAt > startsAt,
      ),
      'Ya tienes una reserva que coincide con ese horario.',
    );
    return this.mutate((state) => {
      const existing = state.reservations.find(
        (item) =>
          item.clientId === actor.id &&
          item.branchId === input.branchId &&
          item.date === input.date &&
          item.startsAt === startsAt,
      );
      const booking: Reservation = {
        ...input,
        startsAt,
        id: existing?.id ?? state.nextId++,
        endsAt: slot.endsAt,
        status: 'BOOKED',
      };
      if (existing) Object.assign(existing, booking);
      else state.reservations.push({ ...booking, clientId: actor.id });
      return booking;
    });
  }

  cancelReservation(id: number): void {
    const actor = this.actor('CLIENT');
    this.mutate((state) => {
      const reservation = state.reservations.find(
        (item) => item.id === id && item.clientId === actor.id,
      );
      requireDemo(reservation, 'No se encontró la reserva.');
      if (reservation.status === 'CANCELLED') return;
      const branch = state.branches.find((item) => item.id === reservation.branchId)!;
      requireDemo(
        reservation.status === 'BOOKED' && branchDateTime(reservation, branch),
        'Solo se pueden cancelar reservas futuras.',
      );
      reservation.status = 'CANCELLED';
    });
  }

  changeRequests(admin: boolean): ChangeRequest[] {
    const actor = this.actor(admin ? 'ADMIN' : 'CLIENT');
    return this.state.changes
      .filter((item) => admin || item.clientId === actor.id)
      .sort((first, second) => second.id - first.id);
  }

  private validateChangeTarget(state: DemoState, clientId: number, input: ChangeInput): void {
    if (input.type === 'BRANCH') {
      requireDemo(
        state.branches.some((item) => item.id === input.targetId) &&
          state.accounts.find((account) => account.id === clientId)?.branchId !== input.targetId,
        'Selecciona una sede distinta a la actual.',
      );
    } else {
      requireDemo(
        state.packages.some((item) => item.id === input.targetId) &&
          state.memberships.find((member) => member.clientId === clientId)?.packageId !==
            input.targetId,
        'Selecciona un plan distinto al actual.',
      );
    }
  }

  submitChange(input: ChangeInput): ChangeRequest {
    const actor = this.actor('CLIENT');
    return this.mutate((state) => {
      this.validateChangeTarget(state, actor.id, input);
      requireDemo(
        !state.changes.some(
          (item) =>
            item.clientId === actor.id && item.type === input.type && item.status === 'PENDING',
        ),
        'Ya tienes una solicitud pendiente de este tipo.',
      );
      requireDemo(input.details.trim(), 'Describe el motivo de la solicitud.');
      const request: ChangeRequest = {
        ...input,
        id: state.nextId++,
        clientId: actor.id,
        details: input.details.trim(),
        requestedOn: today(),
        status: 'PENDING',
        reviewedById: null,
        reviewedOn: null,
        reviewNotes: null,
      };
      state.changes.push(request);
      return request;
    });
  }

  reviewChange(id: number, approved: boolean): ChangeRequest {
    const actor = this.actor('ADMIN');
    return this.mutate((state) => {
      const request = state.changes.find((item) => item.id === id);
      requireDemo(request?.status === 'PENDING', 'Esta solicitud ya fue revisada.');
      if (approved) {
        this.validateChangeTarget(state, request.clientId, request);
        if (request.type === 'BRANCH') {
          state.accounts.find((account) => account.id === request.clientId)!.branchId =
            request.targetId;
        } else {
          state.memberships.find((member) => member.clientId === request.clientId)!.packageId =
            request.targetId;
        }
      }
      request.status = approved ? 'APPROVED' : 'REJECTED';
      request.reviewedById = actor.id;
      request.reviewedOn = today();
      return request;
    });
  }

  staffClients() {
    const actor = this.actor('TRAINER', 'NUTRITIONIST');
    return this.clients()
      .filter(({ id }) => actor.role === 'TRAINER' || this.nutritionAccess(id).enabled)
      .map(({ id, firstName, lastName, age }) => {
        const latest = actor.role === 'TRAINER' ? this.measurements(id).at(-1) : undefined;
        return {
          id,
          firstName,
          lastName,
          age,
          weightKg: latest?.weightKg ?? null,
          heightCm: latest?.heightCm ?? null,
        };
      });
  }

  latestStaffShift() {
    const actor = this.actor('TRAINER', 'NUTRITIONIST');
    return this.state.staffShifts?.filter((shift) => shift.staffId === actor.id).at(-1) ?? null;
  }

  markStaffShift(checkingOut: boolean) {
    const actor = this.actor('TRAINER', 'NUTRITIONIST');
    return this.mutate((state) => {
      const shifts = (state.staffShifts ??= []);
      const open = shifts.find((shift) => shift.staffId === actor.id && !shift.checkedOutAt);
      const timestamp = Date.now();
      const instant = new Date(timestamp).toISOString();
      if (checkingOut) {
        requireDemo(
          open && instant > open.checkedInAt,
          'No hay un turno abierto que puedas cerrar.',
        );
        open.checkedOutAt = instant;
        open.workedSeconds = Math.floor((timestamp - Date.parse(open.checkedInAt)) / 1000);
        return open;
      }

      requireDemo(!open, 'Ya tienes un turno abierto.');
      const branch = state.branches.find((item) => item.id === actor.branchId);
      requireDemo(branch, 'Tu cuenta necesita una sede asignada.');
      const shift: StaffShift = {
        id: state.nextId++,
        staffId: actor.id,
        branchId: branch.id,
        workedOn: branchClock(branch.timeZone, timestamp).date,
        checkedInAt: instant,
        checkedOutAt: null,
        workedSeconds: null,
      };
      shifts.push(shift);
      return shift;
    });
  }

  staffAttendance(month: string, branchId?: number) {
    this.actor('ADMIN');
    const shifts = (this.state.staffShifts ?? []).filter(
      (shift) => shift.workedOn.slice(0, 7) === month && (!branchId || shift.branchId === branchId),
    );
    const staffIds = new Set(shifts.map((shift) => shift.staffId));
    const totals = this.state.accounts
      .filter((account) => staffIds.has(account.id))
      .map(({ id, firstName, lastName }) => ({ staffId: id, firstName, lastName }));
    return { shifts, totals };
  }

  trainingRules() {
    this.actor();
    return this.state.trainingRules ?? demoTrainingRules;
  }

  saveTrainingRule(code: string, input: TrainingRuleInput) {
    this.actor('TRAINER');
    requireDemo(code === 'REST' || code === 'WARM_UP', 'No se encontró la regla de entrenamiento.');
    return this.mutate((state) => {
      const rules = (state.trainingRules ??= structuredClone(demoTrainingRules));
      const rule = rules.find((item) => item.code === code)!;
      Object.assign(rule, input);
      return rule;
    });
  }

  saveExercise(input: ExerciseInput) {
    this.actor('TRAINER');
    requireDemo(Object.values(input).every(Boolean), 'Completa todos los datos del ejercicio.');
    return this.mutate((state) => {
      const exercise = { ...input, id: state.nextId++ };
      state.exercises.push(exercise);
      return exercise;
    });
  }

  exercises() {
    this.actor();
    return this.state.exercises;
  }

  routines(clientId: number) {
    this.client(clientId, 'TRAINER', 'ADMIN', 'CLIENT');
    return this.state.routines.filter((item) => item.clientId === clientId);
  }

  saveRoutine(clientId: number, input: RoutineInput, routineId?: number) {
    const actor = this.actor('TRAINER');
    this.client(clientId, 'TRAINER');
    requireDemo(
      input.name.trim() &&
        input.goal.trim() &&
        input.exercises.length &&
        (!input.endsOn || input.endsOn >= input.startsOn),
      'Revisa las fechas y los ejercicios de la rutina.',
    );
    return this.mutate((state) => {
      const existing = state.routines.find((item) => item.id === routineId);
      requireDemo(
        !routineId || (existing?.trainerId === actor.id && existing.clientId === clientId),
        'Solo puedes editar tus propias rutinas.',
      );
      const routine = { ...input, id: routineId ?? state.nextId++, clientId, trainerId: actor.id };
      if (existing) Object.assign(existing, routine);
      else state.routines.push(routine);
      return routine;
    });
  }

  nutritionAccess(clientId?: number) {
    const actor =
      clientId === undefined ? this.actor('CLIENT') : this.actor('ADMIN', 'NUTRITIONIST');
    const id = clientId ?? actor.id;
    this.client(id);
    const member = this.state.memberships.find((item) => item.clientId === id)!;
    return {
      globalEnabled: false,
      clientEnabled: member.nutritionEnabled,
      enabled: member.nutritionEnabled,
    };
  }

  setNutrition(clientId: number, enabled: boolean) {
    this.client(clientId, 'ADMIN');
    this.mutate((state) => {
      state.memberships.find((item) => item.clientId === clientId)!.nutritionEnabled = enabled;
    });
    return this.nutritionAccess(clientId);
  }

  nutritionPlans(clientId: number) {
    const actor = this.actor('NUTRITIONIST', 'ADMIN', 'CLIENT');
    this.client(clientId);
    const enabled = this.nutritionAccess(actor.role === 'CLIENT' ? undefined : clientId).enabled;
    if (!enabled) throw new HttpErrorResponse({ status: 403 });
    const date = today();
    return this.state.nutritionPlans.filter(
      (item) =>
        item.clientId === clientId &&
        (actor.role !== 'CLIENT' ||
          (item.status === 'ACTIVE' &&
            item.startsOn <= date &&
            (!item.endsOn || date <= item.endsOn))),
    );
  }

  saveNutrition(clientId: number, input: NutritionInput, planId?: number) {
    const actor = this.actor('NUTRITIONIST');
    this.client(clientId, 'NUTRITIONIST');
    requireDemo(
      this.nutritionAccess(clientId).enabled,
      'La nutrición está desactivada para este cliente.',
    );
    requireDemo(
      input.title.trim() &&
        input.guidance.trim() &&
        (!input.endsOn || input.endsOn >= input.startsOn),
      'Revisa el contenido y las fechas del plan.',
    );
    return this.mutate((state) => {
      const existing = state.nutritionPlans.find((item) => item.id === planId);
      requireDemo(
        !planId || (existing?.nutritionistId === actor.id && existing.clientId === clientId),
        'Solo puedes editar tus propios planes.',
      );
      const plan = { ...input, id: planId ?? state.nextId++, clientId, nutritionistId: actor.id };
      if (existing) Object.assign(existing, plan);
      else state.nutritionPlans.push(plan);
      return plan;
    });
  }

  measurements(clientId: number) {
    this.client(clientId);
    if (this.actor().role === 'NUTRITIONIST' && !this.nutritionAccess(clientId).enabled) {
      throw new HttpErrorResponse({ status: 403 });
    }
    return this.state.measurements
      .filter((item) => item.clientId === clientId)
      .map(({ clientId, ...measurement }) => measurement)
      .sort((first, second) => first.measuredOn.localeCompare(second.measuredOn));
  }

  addMeasurement(clientId: number, input: MeasurementInput) {
    const actor = this.actor('ADMIN', 'TRAINER', 'NUTRITIONIST');
    const client = this.client(clientId);
    if (actor.role === 'NUTRITIONIST' && !this.nutritionAccess(clientId).enabled) {
      throw new HttpErrorResponse({ status: 403 });
    }
    requireDemo(
      input.measuredOn <= today() &&
        input.measuredOn >= client.birthDate! &&
        input.weightKg > 0 &&
        input.heightCm > 0 &&
        (input.muscleMassKg === null ||
          (input.muscleMassKg > 0 && input.muscleMassKg <= input.weightKg)),
      'Revisa la fecha y los valores de la medición.',
    );
    return this.mutate((state) => {
      const measurement = {
        ...input,
        id: state.nextId++,
        recordedById: actor.id,
        bodyFatPercent: input.bodyFatPercent ?? null,
        waistCm: input.waistCm ?? null,
      };
      state.measurements.push({ ...measurement, clientId });
      return measurement;
    });
  }
}
