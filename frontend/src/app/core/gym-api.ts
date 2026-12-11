import { SessionStore } from './session';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { DestroyRef, Injectable, Injector, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import { DemoAccountId } from './demo-data';
import { DemoStore } from './demo-store';
import { defaultLandingTheme, landingTheme } from './landing-design';
import {
  Billing,
  Booking,
  Branch,
  BranchInput,
  ChangeInput,
  ChangeRequest,
  Exercise,
  ExerciseInput,
  LandingContent,
  LandingEntry,
  LoginInput,
  Measurement,
  MeasurementInput,
  MembershipPackage,
  MembershipSummary,
  MonthlyReport,
  NutritionAccess,
  NutritionInput,
  NutritionPlan,
  OverdueOverride,
  Payment,
  PaymentMethod,
  PersonalRoutineDay,
  PersonInput,
  Profile,
  Registration,
  Reservation,
  Routine,
  RoutineInput,
  SlotWeek,
  StaffInput,
  StaffAccount,
  StaffClient,
  StaffShift,
  StaffAttendanceReport,
  Token,
  TrainingRule,
  TrainingRuleInput,
} from './models';

type Method = 'GET' | 'POST' | 'PUT' | 'DELETE';

@Injectable({ providedIn: 'root' })
export class GymApi {
  private readonly http = inject(HttpClient);
  private readonly injector = inject(Injector);
  private readonly sessions = inject(SessionStore);
  private readonly pendingBilling = new WeakMap<object, Promise<Billing>>();
  private readonly theme = signal(defaultLandingTheme);
  readonly vidaTheme = this.theme.asReadonly();
  readonly useMock = environment.useMock;

  private async request<T>(
    method: Method,
    path: string,
    mock: (demo: DemoStore) => T | Promise<T>,
    body?: unknown,
  ): Promise<T> {
    if (this.useMock) return structuredClone(await mock(this.injector.get(DemoStore)));
    return firstValueFrom(
      this.http.request<T>(method, `${environment.apiBaseUrl}${path}`, { body, timeout: 15_000 }),
    );
  }

  private async memberRequest<T>(
    method: Method,
    path: string,
    mock: (demo: DemoStore) => T | Promise<T>,
    body?: unknown,
  ): Promise<T> {
    const session = this.sessions.current();
    if (session?.role === 'CLIENT') {
      let billing = this.pendingBilling.get(session);
      if (!billing) {
        billing = this.billing().finally(() => this.pendingBilling.delete(session));
        this.pendingBilling.set(session, billing);
      }
      if ((await billing).status === 'OVERDUE') {
        throw new Error('Tu membresía tiene un pago pendiente');
      }
    }
    return this.request(method, path, mock, body);
  }

  initializeDemo(): void {
    if (this.useMock) this.injector.get(DemoStore);
  }

  resetDemo(): void {
    if (this.useMock) {
      this.injector.get(DemoStore).reset();
      this.theme.set(defaultLandingTheme);
    }
  }

  async quickLogin(id: DemoAccountId): Promise<Token> {
    if (!this.useMock) throw new Error('El acceso rápido está disponible en la demostración.');
    return this.injector.get(DemoStore).quickLogin(id);
  }

  login(input: LoginInput) {
    return this.request<Token>('POST', '/auth/login', (demo) => demo.login(input), input);
  }

  register(input: Registration) {
    return this.request<Token>('POST', '/auth/register', (demo) => demo.register(input), input);
  }

  profile() {
    return this.request<Profile>('GET', '/profile', (demo) => demo.profile());
  }

  updateProfile(input: PersonInput) {
    return this.memberRequest<Profile>(
      'PUT',
      '/profile',
      (demo) => demo.updateProfile(input),
      input,
    );
  }

  clients() {
    return this.request<Profile[]>('GET', '/clients', (demo) => demo.clients());
  }

  staffClients() {
    return this.request<StaffClient[]>('GET', '/staff/clients', (demo) => demo.staffClients());
  }

  latestStaffShift() {
    return this.request<StaffShift | null>('GET', '/attendance/latest', (demo) =>
      demo.latestStaffShift(),
    );
  }

  markStaffShift(checkingOut: boolean, branchId?: number) {
    const checkIn = branchId ? `/attendance/check-in?branchId=${branchId}` : '/attendance/check-in';
    return this.request<StaffShift>(
      'POST',
      checkingOut ? '/attendance/check-out' : checkIn,
      (demo) => demo.markStaffShift(checkingOut, branchId),
    );
  }

  staffAttendance(month: string, branchId?: number) {
    const query = new URLSearchParams({ month });
    if (branchId) query.set('branchId', String(branchId));
    return this.request<StaffAttendanceReport>('GET', `/admin/attendance?${query}`, (demo) =>
      demo.staffAttendance(month, branchId),
    );
  }

  createClient(input: Registration) {
    return this.request<Profile>(
      'POST',
      '/admin/clients',
      (demo) => demo.createClient(input),
      input,
    );
  }

  createStaff(input: StaffInput) {
    return this.request<Profile>('POST', '/admin/staff', (demo) => demo.createStaff(input), input);
  }

  staff() {
    return this.request<StaffAccount[]>('GET', '/admin/staff', (demo) => demo.staff());
  }

  updateStaff(id: number, branchIds: number[], enabled: boolean) {
    return this.request<StaffAccount>(
      'PUT',
      `/admin/staff/${id}`,
      (demo) => demo.updateStaff(id, branchIds, enabled),
      { branchIds, enabled },
    );
  }

  memberships() {
    return this.request<MembershipSummary[]>('GET', '/admin/memberships', (demo) =>
      demo.memberships(),
    );
  }

  monthlyReport(month: string) {
    return this.request<MonthlyReport>(
      'GET',
      `/admin/report?month=${encodeURIComponent(month)}`,
      (demo) => demo.monthlyReport(month),
    );
  }

  landingEntries() {
    return this.request<LandingEntry[]>('GET', '/admin/landing/entries', (demo) =>
      demo.landingEntries(),
    );
  }

  saveLanding(entries: Record<string, string>) {
    return this.request<void>(
      'PUT',
      '/admin/landing/entries',
      (demo) => demo.saveLanding(entries),
      entries,
    );
  }

  saveBranch(input: BranchInput, id?: number) {
    return this.request<Branch>(
      id ? 'PUT' : 'POST',
      id ? `/admin/branches/${id}` : '/admin/branches',
      (demo) => demo.saveBranch(input, id),
      input,
    );
  }

  deleteBranch(id: number) {
    return this.request<void>('DELETE', `/admin/branches/${id}`, (demo) => demo.deleteBranch(id));
  }

  savePackage(id: number, input: Omit<MembershipPackage, 'id' | 'currencyCode'>) {
    return this.request<MembershipPackage>(
      'PUT',
      `/admin/packages/${id}`,
      (demo) => demo.savePackage(id, input),
      input,
    );
  }

  globalNutrition(enabled?: boolean) {
    return this.request<{ enabled: boolean }>(
      enabled === undefined ? 'GET' : 'PUT',
      '/admin/features/nutrition',
      (demo) => demo.globalNutrition(enabled),
      enabled === undefined ? undefined : { enabled },
    );
  }

  async landing() {
    const content = await this.request<LandingContent>('GET', '/landing', (demo) => demo.landing());
    this.theme.set(landingTheme(content.theme));
    return content;
  }

  branches() {
    return this.request<Branch[]>('GET', '/branches', (demo) => demo.branches());
  }

  packages() {
    return this.request<MembershipPackage[]>('GET', '/auth/registration-packages', (demo) =>
      demo.packages(),
    );
  }

  setClosure(id: number, closed: boolean) {
    return this.request<Branch>(
      'PUT',
      `/admin/branches/${id}/closure`,
      (demo) => demo.setClosure(id, closed),
      { closed },
    );
  }

  billing(clientId?: number) {
    const path = clientId === undefined ? '/billing' : `/admin/clients/${clientId}/billing`;
    return this.request<Billing>('GET', path, (demo) => demo.billing(clientId));
  }

  recordPayment(clientId: number, method: PaymentMethod) {
    return this.request<Payment>(
      'POST',
      `/admin/clients/${clientId}/payments`,
      (demo) => demo.recordPayment(clientId, method),
      { method },
    );
  }

  setOverride(clientId: number, mode: OverdueOverride) {
    return this.request<Billing>(
      'PUT',
      `/admin/clients/${clientId}/overdue-override`,
      (demo) => demo.setOverride(clientId, mode),
      { mode },
    );
  }

  slots(branchId: number, weekOf: string) {
    return this.memberRequest<SlotWeek>(
      'GET',
      `/branches/${branchId}/slots?weekOf=${encodeURIComponent(weekOf)}`,
      (demo) => demo.week(branchId, weekOf),
    );
  }

  reservations() {
    return this.memberRequest<Reservation[]>('GET', '/reservations', (demo) => demo.reservations());
  }

  book(input: Booking) {
    return this.memberRequest<Reservation>(
      'POST',
      '/reservations',
      (demo) => demo.book(input),
      input,
    );
  }

  cancelReservation(id: number) {
    return this.memberRequest<void>('DELETE', `/reservations/${id}`, (demo) =>
      demo.cancelReservation(id),
    );
  }

  changeRequests(admin = false) {
    return this.request<ChangeRequest[]>(
      'GET',
      admin ? '/admin/change-requests' : '/change-requests',
      (demo) => demo.changeRequests(admin),
    );
  }

  submitChange(input: ChangeInput) {
    return this.memberRequest<ChangeRequest>(
      'POST',
      '/change-requests',
      (demo) => demo.submitChange(input),
      input,
    );
  }

  reviewChange(id: number, approved: boolean) {
    return this.request<ChangeRequest>(
      'PUT',
      `/admin/change-requests/${id}/review`,
      (demo) => demo.reviewChange(id, approved),
      { approved },
    );
  }

  exercises() {
    return this.memberRequest<Exercise[]>('GET', '/exercises', (demo) => demo.exercises());
  }

  routines(clientId: number) {
    return this.memberRequest<Routine[]>('GET', `/clients/${clientId}/routines`, (demo) =>
      demo.routines(clientId),
    );
  }

  trainingRules() {
    return this.memberRequest<TrainingRule[]>('GET', '/training-rules', (demo) =>
      demo.trainingRules(),
    );
  }

  saveTrainingRule(code: string, input: TrainingRuleInput) {
    return this.request<TrainingRule>(
      'PUT',
      `/staff/training-rules/${code}`,
      (demo) => demo.saveTrainingRule(code, input),
      input,
    );
  }

  saveExercise(input: ExerciseInput) {
    return this.request<Exercise>('POST', '/exercises', (demo) => demo.saveExercise(input), input);
  }

  personalRoutine() {
    return this.memberRequest<PersonalRoutineDay[]>('GET', '/profile/personal-routine', (demo) =>
      demo.personalRoutine(),
    );
  }

  savePersonalRoutine(day: number, exercises: string) {
    return this.memberRequest<PersonalRoutineDay>(
      'PUT',
      `/profile/personal-routine/${day}`,
      (demo) => demo.savePersonalRoutine(day, exercises),
      { exercises },
    );
  }

  saveRoutine(clientId: number, input: RoutineInput, id?: number) {
    return this.request<Routine>(
      id ? 'PUT' : 'POST',
      id ? `/routines/${id}` : `/clients/${clientId}/routines`,
      (demo) => demo.saveRoutine(clientId, input, id),
      input,
    );
  }

  ownNutrition() {
    return this.memberRequest<{ enabled: boolean }>('GET', '/features/nutrition', (demo) =>
      demo.nutritionAccess(),
    );
  }

  clientNutrition(clientId: number) {
    return this.request<NutritionAccess>(
      'GET',
      `/admin/clients/${clientId}/features/nutrition`,
      (demo) => demo.nutritionAccess(clientId),
    );
  }

  setNutrition(clientId: number, enabled: boolean | null) {
    return this.request<NutritionAccess>(
      enabled === null ? 'DELETE' : 'PUT',
      `/admin/clients/${clientId}/features/nutrition`,
      (demo) => demo.setNutrition(clientId, enabled),
      enabled === null ? undefined : { enabled },
    );
  }

  nutritionPlans(clientId: number) {
    return this.memberRequest<NutritionPlan[]>(
      'GET',
      `/clients/${clientId}/nutrition-plans`,
      (demo) => demo.nutritionPlans(clientId),
    );
  }

  saveNutrition(clientId: number, input: NutritionInput, id?: number) {
    return this.request<NutritionPlan>(
      id ? 'PUT' : 'POST',
      id ? `/nutrition-plans/${id}` : `/clients/${clientId}/nutrition-plans`,
      (demo) => demo.saveNutrition(clientId, input, id),
      input,
    );
  }

  measurements(clientId: number) {
    return this.request<Measurement[]>('GET', `/clients/${clientId}/measurements`, (demo) =>
      demo.measurements(clientId),
    );
  }

  addMeasurement(clientId: number, input: MeasurementInput) {
    return this.request<Measurement>(
      'POST',
      `/clients/${clientId}/measurements`,
      (demo) => demo.addMeasurement(clientId, input),
      input,
    );
  }
}

const httpMessages: Record<number, string> = {
  0: 'No se pudo conectar con el servicio. Comprueba que esté en ejecución.',
  400: 'Revisa los datos e inténtalo de nuevo.',
  401: 'Correo o contraseña incorrectos, o la sesión venció.',
  403: 'Tu cuenta no tiene acceso a esta operación.',
  404: 'No se encontró el registro solicitado.',
  409: 'La operación entra en conflicto con los datos actuales.',
};

export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    return httpMessages[error.status] ?? 'El servicio no pudo completar la operación.';
  }
  return error instanceof Error ? error.message : 'No se pudo completar la operación.';
}

type FeedbackKind = 'error' | 'success' | 'warning';

export class Operation {
  readonly busy = signal(false);
  readonly failed = signal(false);
  private readonly currentFeedback = signal<{ text: string; kind: FeedbackKind } | null>(null);
  readonly feedback = this.currentFeedback.asReadonly();
  private timer?: ReturnType<typeof setTimeout>;
  private view = 0;
  private runningView?: number;
  private destroyed = false;

  constructor() {
    inject(DestroyRef).onDestroy(() => {
      this.destroyed = true;
      this.clear();
    });
  }

  dismiss(): void {
    clearTimeout(this.timer);
    this.currentFeedback.set(null);
  }

  clear(): void {
    this.view++;
    this.dismiss();
  }

  showNotice(text: string, kind: FeedbackKind = 'success'): void {
    if (this.destroyed || (this.runningView !== undefined && this.runningView !== this.view))
      return;
    this.dismiss();
    this.currentFeedback.set({ text, kind });
    this.timer = setTimeout(() => this.dismiss(), 3800);
  }

  async run(action: () => Promise<void>): Promise<void> {
    if (this.busy() || this.destroyed) return;
    this.dismiss();
    this.failed.set(false);
    this.runningView = this.view;
    this.busy.set(true);
    try {
      await action();
    } catch (error) {
      this.failed.set(true);
      this.showNotice(errorMessage(error), 'error');
    } finally {
      this.runningView = undefined;
      this.busy.set(false);
    }
  }
}
