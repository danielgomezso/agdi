import { TranslationService } from './core/translation.service';
import { OperationFeedback } from './core/operation-feedback';
import { Component, computed, inject, signal } from '@angular/core';
import { branchTimestamp, today } from './core/dates';
import { formData, readText } from './core/form-data';
import { GymApi, Operation } from './core/gym-api';
import { nutritionLabels, weekdays } from './core/labels';
import {
  Branch,
  Exercise,
  ExerciseAssignment,
  Measurement,
  NutritionPlan,
  NutritionStatus,
  Profile,
  Routine,
  StaffClient,
  StaffShift,
  TrainingRule,
} from './core/models';
import { SessionStore } from './core/session';

@Component({
  imports: [OperationFeedback],
  host: { class: 'brand-page agdi-page' },
  styleUrl: './staff.scss',
  templateUrl: './staff.html',
})
export class Staff {
  protected readonly language = inject(TranslationService);
  private readonly api = inject(GymApi);
  protected readonly trainer = inject(SessionStore).role() === 'TRAINER';
  protected readonly profile = signal<Profile | null>(null);
  protected readonly clients = signal<(StaffClient & Pick<Profile, 'email' | 'branchId'>)[]>([]);
  protected readonly search = signal('');
  protected readonly filteredClients = computed(() => {
    const normalize = (value: string) =>
      value.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
    const query = normalize(this.search().trim());
    return this.clients().filter((client) =>
      [
        `${client.firstName} ${client.lastName}`,
        client.email,
        this.branchName(client.branchId),
      ].some((value) => normalize(value).includes(query)),
    );
  });
  protected readonly branches = signal<Branch[]>([]);
  protected readonly shift = signal<StaffShift | null>(null);
  protected readonly attendanceBranch = signal(0);
  protected readonly attendanceReady = signal(false);
  protected readonly attendanceOperation = new Operation();
  protected readonly shiftOpen = computed(() =>
    Boolean(this.shift() && !this.shift()?.checkedOutAt),
  );
  protected readonly rules = signal<TrainingRule[]>([]);
  protected readonly activeDay = signal(1);
  protected readonly showExerciseForm = signal(false);
  protected readonly exercises = signal<Exercise[]>([]);
  protected readonly selectedClient = signal(0);
  protected readonly details = signal<{
    routines: Routine[];
    plans: NutritionPlan[];
    measurements: Measurement[];
  } | null>(null);
  protected readonly editedRoutine = signal<Routine | null>(null);
  protected readonly editedPlan = signal<NutritionPlan | null>(null);
  protected readonly exerciseRows = signal<ExerciseAssignment[]>([]);
  protected readonly showRoutineForm = signal(false);
  protected readonly showNutritionForm = signal(false);
  protected readonly operation = new Operation();
  protected readonly loadOperation = new Operation();
  protected readonly clientOperation = new Operation();
  protected readonly today = today();
  protected readonly weekdays = weekdays;
  protected readonly nutritionLabels = nutritionLabels;
  protected readonly selected = computed(() =>
    this.clients().find((item) => item.id === this.selectedClient()),
  );
  protected readonly dayRows = computed(() =>
    this.exerciseRows()
      .map((row, index) => ({ row, index }))
      .filter(({ row }) => row.isoDayOfWeek === this.activeDay()),
  );

  constructor() {
    void this.load();
    void this.refreshAttendance();
  }

  protected load(): Promise<void> {
    return this.loadOperation.run(async () => {
      const [profile, clients, directory, branches, exercises, rules] = await Promise.all([
        this.api.profile(),
        this.api.staffClients(),
        this.api.clients(),
        this.api.branches(),
        this.trainer ? this.api.exercises() : Promise.resolve([]),
        this.trainer ? this.api.trainingRules() : Promise.resolve([]),
      ]);
      this.attendanceBranch.set(profile.branchIds[0] ?? 0);
      this.profile.set(profile);
      const profiles = new Map(directory.map((client) => [client.id, client]));
      this.clients.set(
        clients.map((client) => {
          const entry = profiles.get(client.id);
          return { ...client, email: entry?.email ?? '', branchId: entry?.branchId ?? null };
        }),
      );
      this.branches.set(branches);
      this.exercises.set(exercises);
      this.rules.set(rules.filter(({ code }) => code === 'REST' || code === 'WARM_UP'));
    });
  }

  protected branchName(id: number | null | undefined): string {
    return (
      this.branches().find((branch) => branch.id === id)?.name ??
      (id ? this.language.text('Sede {0}', id) : 'Sin sede asignada')
    );
  }

  protected assignedBranchNames(ids: number[]): string {
    return ids.map((id) => this.branchName(id)).join(', ') || 'Sin sedes asignadas';
  }

  protected shiftTime(instant: string, branchId: number): string {
    const zone = this.branches().find((branch) => branch.id === branchId)?.timeZone;
    return branchTimestamp(instant, zone);
  }

  protected refreshAttendance(): Promise<void> {
    return this.attendanceOperation.run(async () => {
      this.shift.set(await this.api.latestStaffShift());
      this.attendanceReady.set(true);
    });
  }

  protected markAttendance(): void {
    const checkingOut = this.shiftOpen();
    void this.attendanceOperation.run(async () => {
      this.attendanceReady.set(false);
      this.shift.set(
        await this.api.markStaffShift(checkingOut, this.attendanceBranch() || undefined),
      );
      this.attendanceReady.set(true);
      this.attendanceOperation.showNotice(
        checkingOut ? 'Salida registrada.' : 'Entrada registrada.',
      );
    });
  }

  protected saveRule(event: SubmitEvent, rule: TrainingRule): void {
    const data = formData(event);
    void this.operation.run(async () => {
      const saved = await this.api.saveTrainingRule(rule.code, {
        title: rule.title,
        instructions: readText(data, 'instructions'),
        setRestSeconds: this.optionalNumber(data, 'setRestSeconds'),
        exerciseRestSeconds: this.optionalNumber(data, 'exerciseRestSeconds'),
      });
      this.rules.update((rules) => rules.map((item) => (item.code === saved.code ? saved : item)));
      this.operation.showNotice('Regla de entrenamiento guardada.');
    });
  }

  protected isExerciseOnDay(day: number): (exercise: ExerciseAssignment) => boolean {
    return (exercise) => exercise.isoDayOfWeek === day;
  }

  protected exerciseName(id: number): string {
    return this.exercises().find((exercise) => exercise.id === id)?.name ?? 'Ejercicio';
  }

  protected saveExercise(event: SubmitEvent): void {
    const data = formData(event);
    void this.operation.run(async () => {
      const exercise = await this.api.saveExercise({
        name: readText(data, 'name'),
        muscleGroup: readText(data, 'muscleGroup'),
        equipment: readText(data, 'equipment'),
        instructions: readText(data, 'instructions'),
      });
      this.exercises.update((items) => [...items, exercise]);
      const emptyRow = this.dayRows().find(({ row }) => !row.exerciseId);
      if (this.showRoutineForm() && emptyRow) {
        this.exerciseRows.update((rows) =>
          rows.map((row, index) =>
            index === emptyRow.index ? { ...row, exerciseId: exercise.id } : row,
          ),
        );
      }
      this.showExerciseForm.set(false);
      this.operation.showNotice('Ejercicio añadido al catálogo.');
    });
  }

  protected clearFeedback(): void {
    this.operation.clear();
    this.loadOperation.clear();
    this.clientOperation.clear();
    this.attendanceOperation.clear();
  }

  protected selectClient(id: number): void {
    this.selectedClient.set(id);
    this.showRoutineForm.set(false);
    this.showExerciseForm.set(false);
    this.showNutritionForm.set(false);
    this.clearFeedback();
    void this.loadClient();
  }

  protected loadClient(): Promise<void> {
    return this.clientOperation.run(async () => {
      const id = this.selectedClient();
      this.details.set(null);
      if (!id) return;
      const [routines, measurements, plans] = await Promise.all([
        this.trainer ? this.api.routines(id) : Promise.resolve([]),
        this.api.measurements(id),
        this.trainer ? Promise.resolve([]) : this.api.nutritionPlans(id),
      ]);
      this.details.set({ routines, measurements, plans });
    });
  }

  protected editRoutine(routine: Routine | null): void {
    this.clearFeedback();
    this.editedRoutine.set(routine);
    this.exerciseRows.set(routine ? [...routine.exercises] : []);
    this.activeDay.set(routine?.exercises[0]?.isoDayOfWeek ?? 1);
    if (!routine) this.addExerciseRow();
    this.showRoutineForm.set(true);
  }

  protected addExerciseRow(): void {
    this.exerciseRows.update((rows) => [
      ...rows,
      {
        exerciseId: 0,
        isoDayOfWeek: this.activeDay(),
        exerciseOrder: 1,
        setCount: 3,
        repetitionCount: 10,
        durationSeconds: null,
        restSeconds: this.rules().find(({ code }) => code === 'REST')?.setRestSeconds ?? 60,
      },
    ]);
  }

  protected captureExercise(index: number, row: HTMLElement): void {
    const field = (name: string) =>
      row.querySelector<HTMLInputElement>(`[name="${name}-${index}"]`)?.value ?? '';
    this.exerciseRows.update((rows) =>
      rows.map((item, rowIndex) =>
        index !== rowIndex
          ? item
          : {
              ...item,
              exerciseId: Number(field('exercise')),
              setCount: Number(field('sets')),
              repetitionCount: Number(field('repetitions')) || null,
              durationSeconds: Number(field('duration')) || null,
              restSeconds: field('rest') === '' ? NaN : Number(field('rest')),
            },
      ),
    );
  }

  protected removeExerciseRow(index: number): void {
    this.exerciseRows.update((rows) => rows.filter((_, rowIndex) => rowIndex !== index));
  }

  protected saveRoutine(event: SubmitEvent): void {
    const data = formData(event);
    void this.operation.run(async () => {
      const perDay = new Map<number, number>();
      if (!this.exerciseRows().length || this.exerciseRows().some((row) => !row.exerciseId)) {
        throw new Error('Selecciona un ejercicio del catálogo en cada fila de la rutina.');
      }
      const exercises = this.exerciseRows().map((row) => {
        const { isoDayOfWeek, repetitionCount, durationSeconds } = row;
        const exerciseOrder = (perDay.get(isoDayOfWeek) ?? 0) + 1;
        perDay.set(isoDayOfWeek, exerciseOrder);
        if (Boolean(repetitionCount) === Boolean(durationSeconds)) {
          throw new Error('Indica repeticiones o duración para cada ejercicio.');
        }
        if (
          !Number.isInteger(row.setCount) ||
          row.setCount < 1 ||
          row.setCount > 32767 ||
          (repetitionCount !== null &&
            (!Number.isInteger(repetitionCount) ||
              repetitionCount < 1 ||
              repetitionCount > 32767)) ||
          (durationSeconds !== null &&
            (!Number.isInteger(durationSeconds) ||
              durationSeconds < 1 ||
              durationSeconds > 2147483647)) ||
          !Number.isInteger(row.restSeconds) ||
          row.restSeconds < 0 ||
          row.restSeconds > 2147483647
        ) {
          throw new Error(
            `Revisa las series, repeticiones, duración y descanso del ${weekdays[isoDayOfWeek - 1]}.`,
          );
        }
        return { ...row, exerciseOrder };
      });
      const routine = await this.api.saveRoutine(
        this.selectedClient(),
        {
          exercises,
          name: readText(data, 'name'),
          goal: readText(data, 'goal'),
          startsOn: readText(data, 'startsOn'),
          endsOn: readText(data, 'endsOn') || null,
        },
        this.editedRoutine()?.id,
      );
      this.details.update(
        (details) =>
          details && {
            ...details,
            routines: [routine, ...details.routines.filter((item) => item.id !== routine.id)],
          },
      );
      this.showRoutineForm.set(false);
      this.showExerciseForm.set(false);
      this.operation.showNotice('Rutina guardada.');
    });
  }

  protected editPlan(plan: NutritionPlan | null): void {
    this.clearFeedback();
    this.editedPlan.set(plan);
    this.showNutritionForm.set(true);
  }

  protected savePlan(event: SubmitEvent): void {
    const data = formData(event);
    void this.operation.run(async () => {
      const plan = await this.api.saveNutrition(
        this.selectedClient(),
        {
          title: readText(data, 'title'),
          guidance: readText(data, 'guidance'),
          mealSchedule: readText(data, 'mealSchedule'),
          allowedFoods: readText(data, 'allowedFoods'),
          restrictedFoods: readText(data, 'restrictedFoods'),
          startsOn: readText(data, 'startsOn'),
          endsOn: readText(data, 'endsOn') || null,
          status: data.get('status') as NutritionStatus,
        },
        this.editedPlan()?.id,
      );
      this.details.update(
        (details) =>
          details && {
            ...details,
            plans: [plan, ...details.plans.filter((item) => item.id !== plan.id)],
          },
      );
      this.showNutritionForm.set(false);
      this.operation.showNotice('Plan nutricional guardado.');
    });
  }

  private optionalNumber(data: FormData, name: string): number | null {
    const value = readText(data, name);
    return value === '' ? null : Number(value);
  }

  protected musclePercent(record: Measurement): number | null {
    return (
      record.musclePercent ??
      (record.muscleMassKg === null
        ? null
        : Math.round((record.muscleMassKg / record.weightKg) * 1000) / 10)
    );
  }

  protected addMeasurement(event: SubmitEvent): void {
    const data = formData(event);
    const form = event.currentTarget as HTMLFormElement;
    void this.operation.run(async () => {
      const measurement = await this.api.addMeasurement(this.selectedClient(), {
        measuredOn: readText(data, 'measuredOn'),
        weightKg: Number(data.get('weightKg')),
        heightCm: Number(data.get('heightCm')),
        muscleMassKg: this.optionalNumber(data, 'muscleMassKg'),
        musclePercent: this.optionalNumber(data, 'musclePercent'),
        bodyFatPercent: this.optionalNumber(data, 'bodyFatPercent'),
        waistCm: this.optionalNumber(data, 'waistCm'),
      });
      this.details.update(
        (details) =>
          details && {
            ...details,
            measurements: [...details.measurements, measurement].sort((first, second) =>
              first.measuredOn.localeCompare(second.measuredOn),
            ),
          },
      );
      form.reset();
      this.clients.update((clients) =>
        clients.map((client) => {
          if (!this.trainer || client.id !== this.selectedClient()) return client;
          const latest = this.details()?.measurements.at(-1);
          return latest
            ? { ...client, weightKg: latest.weightKg, heightCm: latest.heightCm }
            : client;
        }),
      );
      this.operation.showNotice('Medición registrada.');
    });
  }
}
