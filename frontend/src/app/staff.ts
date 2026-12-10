import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { today } from './core/dates';
import { formData, readText } from './core/form-data';
import { GymApi, Operation } from './core/gym-api';
import { nutritionLabels, weekdays } from './core/labels';
import {
  Exercise,
  ExerciseAssignment,
  Measurement,
  NutritionPlan,
  NutritionStatus,
  Profile,
  Routine,
} from './core/models';
import { SessionStore } from './core/session';

@Component({
  host: { class: 'brand-page agdi-page' },
  templateUrl: './staff.html',
})
export class Staff {
  private readonly api = inject(GymApi);
  protected readonly trainer = inject(SessionStore).role() === 'TRAINER';
  protected readonly profile = signal<Profile | null>(null);
  protected readonly clients = signal<Profile[]>([]);
  protected readonly exercises = signal<Exercise[]>([]);
  protected readonly selectedClient = signal(0);
  protected readonly details = signal<{
    routines: Routine[];
    plans: NutritionPlan[] | null;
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
  protected readonly selectedName = computed(() => {
    const client = this.clients().find((item) => item.id === this.selectedClient());
    return client ? `${client.firstName} ${client.lastName}` : '';
  });

  constructor() {
    void this.load();
  }

  protected load(): Promise<void> {
    return this.loadOperation.run(async () => {
      const [profile, clients, exercises] = await Promise.all([
        this.api.profile(),
        this.api.clients(),
        this.trainer ? this.api.exercises() : Promise.resolve([]),
      ]);
      this.profile.set(profile);
      this.clients.set(clients);
      this.exercises.set(exercises);
    });
  }

  protected selectClient(value: string): void {
    this.selectedClient.set(Number(value));
    this.showRoutineForm.set(false);
    this.showNutritionForm.set(false);
    this.operation.error.set('');
    this.operation.notice.set('');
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
        this.trainer ? Promise.resolve(null) : this.loadPlans(id),
      ]);
      this.details.set({ routines, measurements, plans });
    });
  }

  private async loadPlans(id: number): Promise<NutritionPlan[] | null> {
    try {
      return await this.api.nutritionPlans(id);
    } catch (error) {
      if (error instanceof HttpErrorResponse && error.status === 403) return null;
      throw error;
    }
  }

  protected editRoutine(routine: Routine | null): void {
    this.editedRoutine.set(routine);
    this.exerciseRows.set(routine ? [...routine.exercises] : []);
    if (!routine) this.addExerciseRow();
    this.showRoutineForm.set(true);
  }

  protected addExerciseRow(): void {
    this.exerciseRows.update((rows) => [
      ...rows,
      {
        exerciseId: 0,
        isoDayOfWeek: 1,
        exerciseOrder: 1,
        setCount: 3,
        repetitionCount: 10,
        durationSeconds: null,
        restSeconds: 60,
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
              isoDayOfWeek: Number(field('day')),
              setCount: Number(field('sets')),
              repetitionCount: Number(field('repetitions')) || null,
              durationSeconds: Number(field('duration')) || null,
              restSeconds: Number(field('rest')),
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
      const exercises = this.exerciseRows().map((_, index) => {
        const isoDayOfWeek = Number(data.get(`day-${index}`));
        const exerciseOrder = (perDay.get(isoDayOfWeek) ?? 0) + 1;
        perDay.set(isoDayOfWeek, exerciseOrder);
        const repetitionCount = Number(data.get(`repetitions-${index}`)) || null;
        const durationSeconds = Number(data.get(`duration-${index}`)) || null;
        if (Boolean(repetitionCount) === Boolean(durationSeconds)) {
          throw new Error('Indica repeticiones o duración para cada ejercicio.');
        }
        return {
          exerciseId: Number(data.get(`exercise-${index}`)),
          isoDayOfWeek,
          exerciseOrder,
          setCount: Number(data.get(`sets-${index}`)),
          repetitionCount,
          durationSeconds,
          restSeconds: Number(data.get(`rest-${index}`)),
        };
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
      this.operation.notice.set('Rutina guardada.');
    });
  }

  protected editPlan(plan: NutritionPlan | null): void {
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
            plans: [plan, ...(details.plans ?? []).filter((item) => item.id !== plan.id)],
          },
      );
      this.showNutritionForm.set(false);
      this.operation.notice.set('Plan nutricional guardado.');
    });
  }

  protected addMeasurement(event: SubmitEvent): void {
    const data = formData(event);
    const form = event.currentTarget as HTMLFormElement;
    void this.operation.run(async () => {
      const measurement = await this.api.addMeasurement(this.selectedClient(), {
        measuredOn: readText(data, 'measuredOn'),
        weightKg: Number(data.get('weightKg')),
        heightCm: Number(data.get('heightCm')),
        muscleMassKg: Number(data.get('muscleMassKg')) || null,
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
      this.operation.notice.set('Medición registrada.');
    });
  }
}
