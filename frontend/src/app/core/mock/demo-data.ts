import { addDays, gymTimeZone, today } from '../../shared/utils/dates';
import {
  Branch,
  ChangeRequest,
  Exercise,
  LandingContent,
  Measurement,
  MembershipPackage,
  OverdueOverride,
  Payment,
  Profile,
  Reservation,
  Routine,
  NutritionPlan,
  Schedule,
  StaffShift,
  TrainingRule,
  Role,
  PersonalRoutineDay,
} from '../models/models';

export interface DemoAccount extends Omit<Profile, 'age'> {
  credential: { salt: string; hash: string } | null;
  enabled?: boolean;
}

export interface DemoMembership {
  clientId: number;
  packageId: number;
  override: OverdueOverride;
  nutritionEnabled: boolean;
  nutritionOverride?: boolean | null;
  payments: Payment[];
}

export interface DemoState {
  nextId: number;
  accounts: DemoAccount[];
  branches: Branch[];
  packages: MembershipPackage[];
  memberships: DemoMembership[];
  reservations: (Reservation & { clientId: number })[];
  changes: ChangeRequest[];
  exercises: Exercise[];
  routines: Routine[];
  nutritionPlans: NutritionPlan[];
  measurements: (Measurement & { clientId: number })[];
  landing: LandingContent;
  landingEntries?: Record<string, string>;
  globalNutrition?: boolean;
  staffShifts?: StaffShift[];
  trainingRules?: TrainingRule[];
  personalRoutines?: Record<number, PersonalRoutineDay[]>;
}

export const demoAccounts = [
  { id: 1, label: 'Administrador', description: 'Clientes, pagos y aprobaciones' },
  { id: 2, label: 'Entrenador', description: 'Rutinas y seguimiento' },
  { id: 4, label: 'Nutricionista', description: 'Planes nutricionales y mediciones' },
  { id: 5, label: 'Cliente al día', description: 'Con nutrición activa' },
  { id: 6, label: 'Cliente moroso', description: 'Con alerta y reservas restringidas' },
] as const;

export type DemoAccountId = (typeof demoAccounts)[number]['id'];
export const demoPassword = 'VidaFitnessDemo!';

export const demoLanding: LandingContent = {
  gymName: 'Vida Fitness',
  hero: {
    title: 'Tu espacio para entrenar',
    description:
      'Entrena a tu ritmo en Escazú o Heredia. Nuestro equipo te acompaña desde tu primera sesión.',
  },
  about: {
    title: 'Una comunidad que se mueve contigo',
    description:
      'Creamos Vida Fitness para que personas con distintos objetivos puedan entrenar en el mismo lugar, aprender juntas y celebrar sus avances.',
  },
  buttons: { plans: 'Ver planes', branches: 'Sedes', portal: 'Ir al portal del cliente' },
  demoNotice: 'Vida Fitness es un gimnasio ficticio de la demostración de AGDI.',
  benefits:
    'Entrenamiento guiado|Nuestro equipo te ayuda a empezar y mejorar tu técnica.;Cupos reservables|Elige con anticipación un horario en tu sede.;Seguimiento personal|Consulta tus rutinas y tus avances desde el portal.',
  story: {
    mission: 'Hacer del movimiento un hábito accesible y acompañarte en cada etapa.',
    vision: 'Construir una comunidad que disfrute entrenar y cuide su bienestar a largo plazo.',
    values: 'Respeto, constancia, inclusión y trabajo en equipo.',
    team: 'Diego Solano Ruiz|Entrenador en Escazú|Te acompaña a ganar fuerza con una técnica sólida.;Valeria Rojas León|Entrenadora en Heredia|Te ayuda a encontrar una rutina que disfrutes.;Andrea Chaves Soto|Nutricionista|Te orienta para crear hábitos que acompañen tu entrenamiento.',
  },
  contact: {
    email: 'hola@vidafitness.example',
    instagramUrl: 'https://www.instagram.com/',
    facebookUrl: 'https://www.facebook.com/',
  },
};

export const demoTrainingRules = [
  {
    code: 'WARM_UP',
    title: 'Empieza con un calentamiento',
    instructions: 'Dedica de cinco a diez minutos a moverte a ritmo suave antes de tus series.',
  },
  {
    code: 'TECHNIQUE',
    title: 'Cuida la técnica',
    instructions: 'Pide al entrenador que revise tu ejecución si tienes dudas.',
  },
  {
    code: 'REST',
    setRestSeconds: 60,
    exerciseRestSeconds: 90,
    title: 'Respeta el descanso entre series',
    instructions: 'Usa las pausas de tu rutina para recuperarte.',
  },
  {
    code: 'HYDRATION',
    title: 'Ten agua a mano',
    instructions: 'Lleva tu botella y aprovecha los descansos para hidratarte.',
  },
];

function schedules(opensAt: string, closesAt: string, saturdayCloses: string): Schedule[] {
  return [
    ...[1, 2, 3, 4, 5].map((isoDayOfWeek) => ({ isoDayOfWeek, opensAt, closesAt })),
    { isoDayOfWeek: 6, opensAt: '07:00:00', closesAt: saturdayCloses },
    { isoDayOfWeek: 7, opensAt: '08:00:00', closesAt: '12:00:00' },
  ];
}

export function createDemoState(): DemoState {
  const day = today();
  const monthStart = `${day.slice(0, 7)}-01`;
  const joinedOn = addDays(day, -100);
  const account = (
    id: number,
    role: Role,
    branches: number | number[] | null,
    firstName: string,
    lastName: string,
    email: string,
    birthDate: string | null = null,
  ): DemoAccount => ({
    id,
    role,
    branchId: role === 'CLIENT' && typeof branches === 'number' ? branches : null,
    branchIds: branches === null || role === 'CLIENT' ? [] : [branches].flat(),
    firstName,
    lastName,
    email,
    birthDate,
    joinedOn: birthDate ? joinedOn : null,
    credential: null,
  });
  const payment = (id: number, packageId: number, amountDue: number, paid: boolean): Payment => ({
    id,
    packageId,
    startsOn: monthStart,
    endsOn: addDays(monthStart, packageId === 3 ? 89 : 29),
    dueOn: monthStart,
    amountDue,
    currencyCode: 'CRC',
    status: paid ? 'PAID' : 'OVERDUE',
    paidOn: paid ? monthStart : null,
    method: paid ? 'CARD' : null,
  });
  const membership = (
    clientId: number,
    packageId: number,
    paymentHistory: Payment[],
    override: OverdueOverride = 'AUTOMATIC',
    nutritionEnabled = false,
  ): DemoMembership => ({
    clientId,
    packageId,
    payments: paymentHistory,
    override,
    nutritionEnabled,
  });
  const branch = (
    id: number,
    name: string,
    address: string,
    phone: string,
    timetable: Schedule[],
  ): Branch => ({
    id,
    name,
    address,
    phone,
    timeZone: gymTimeZone,
    status: 'CLOSED',
    exceptionallyClosed: false,
    slotCapacity: 12,
    schedules: timetable,
  });

  return {
    nextId: 100,
    landing: structuredClone(demoLanding),
    personalRoutines: {},
    branches: [
      branch(
        1,
        'Vida Fitness Escazú',
        'San Rafael de Escazú, Plaza Los Laureles, segundo piso',
        '+506 4000-0101',
        schedules('05:30:00', '21:30:00', '16:00:00'),
      ),
      branch(
        2,
        'Vida Fitness Heredia',
        'Mercedes Norte, Centro Comercial La Arboleda, local 4',
        '+506 4000-0102',
        schedules('06:00:00', '21:00:00', '15:00:00'),
      ),
    ],
    packages: [
      {
        id: 1,
        name: 'Esencial',
        description: 'Entrenamiento en tu sede y orientación inicial.',
        durationDays: 30,
        price: 22000,
        currencyCode: 'CRC',
      },
      {
        id: 2,
        name: 'Integral',
        description: 'Acceso a ambas sedes, rutina personalizada y seguimiento nutricional.',
        durationDays: 30,
        price: 38500,
        currencyCode: 'CRC',
      },
      {
        id: 3,
        name: 'Trimestre Activo',
        description: 'Tres meses de acceso a ambas sedes, evaluación y rutina guiada.',
        durationDays: 90,
        price: 59000,
        currencyCode: 'CRC',
      },
    ],
    accounts: [
      account(1, 'ADMIN', null, 'Sofía', 'Mora Vargas', 'sofia.mora@vidafitness.example'),
      account(2, 'TRAINER', 1, 'Diego', 'Solano Ruiz', 'diego.solano@vidafitness.example'),
      account(3, 'TRAINER', [1, 2], 'Valeria', 'Rojas León', 'valeria.rojas@vidafitness.example'),
      account(4, 'NUTRITIONIST', 1, 'Andrea', 'Chaves Soto', 'andrea.chaves@vidafitness.example'),
      account(
        5,
        'CLIENT',
        1,
        'Mariana',
        'Jiménez Arias',
        'mariana.jimenez@example.com',
        '1995-04-17',
      ),
      account(6, 'CLIENT', 2, 'Luis', 'Vargas Rojas', 'luis.vargas@example.com', '1989-08-23'),
      account(7, 'CLIENT', 2, 'Camila', 'Méndez Castro', 'camila.mendez@example.com', '1999-01-28'),
      account(8, 'CLIENT', 1, 'Daniel', 'Aguilar Vega', 'daniel.aguilar@example.com', '1992-06-12'),
    ],
    memberships: [
      membership(5, 2, [payment(1, 2, 38500, true)], 'AUTOMATIC', true),
      membership(6, 1, [payment(2, 1, 22000, false)], 'AUTOMATIC'),
      membership(7, 1, [payment(3, 1, 22000, true)]),
      membership(8, 3, [payment(4, 3, 59000, true)]),
    ],
    reservations: [
      {
        id: 1,
        clientId: 5,
        branchId: 1,
        date: addDays(day, -2),
        startsAt: '08:00:00',
        endsAt: '09:00:00',
        status: 'ATTENDED',
      },
      {
        id: 2,
        clientId: 7,
        branchId: 2,
        date: addDays(day, 2),
        startsAt: '09:00:00',
        endsAt: '10:00:00',
        status: 'BOOKED',
      },
    ],
    changes: [
      {
        id: 1,
        clientId: 7,
        type: 'MEMBERSHIP',
        targetId: 2,
        details: 'Quiero pasar al plan Integral.',
        requestedOn: addDays(day, -2),
        status: 'PENDING',
        reviewedById: null,
        reviewedOn: null,
        reviewNotes: null,
      },
    ],
    exercises: [
      {
        id: 1,
        name: 'Sentadilla con mancuerna al pecho',
        muscleGroup: 'Piernas y glúteos',
        equipment: 'Mancuerna',
        instructions:
          'Sostén la mancuerna frente al pecho y flexiona caderas y rodillas con control.',
      },
      {
        id: 2,
        name: 'Remo sentado en polea',
        muscleGroup: 'Espalda',
        equipment: 'Polea baja',
        instructions: 'Lleva el agarre hacia el abdomen y extiende los brazos lentamente.',
      },
      {
        id: 3,
        name: 'Press de pecho con mancuernas',
        muscleGroup: 'Pecho y tríceps',
        equipment: 'Banco plano y mancuernas',
        instructions:
          'Baja las mancuernas de forma controlada sin perder la alineación de las muñecas.',
      },
      {
        id: 4,
        name: 'Puente de glúteos',
        muscleGroup: 'Glúteos',
        equipment: 'Colchoneta',
        instructions: 'Presiona con los talones y eleva la cadera con control.',
      },
      {
        id: 5,
        name: 'Plancha de antebrazos',
        muscleGroup: 'Abdomen',
        equipment: 'Colchoneta',
        instructions: 'Apoya los antebrazos y mantén la alineación del cuerpo mientras respiras.',
      },
      {
        id: 6,
        name: 'Caminata en banda',
        muscleGroup: 'Cardiovascular',
        equipment: 'Caminadora',
        instructions: 'Empieza a baja velocidad y ajusta el ritmo progresivamente.',
      },
    ],
    routines: [
      {
        id: 1,
        clientId: 5,
        trainerId: 2,
        name: 'Fuerza de cuerpo completo',
        goal: 'Mejorar la técnica y ganar fuerza con dos sesiones por semana.',
        startsOn: monthStart,
        endsOn: null,
        exercises: [
          {
            exerciseId: 1,
            isoDayOfWeek: 2,
            exerciseOrder: 1,
            setCount: 3,
            repetitionCount: 10,
            durationSeconds: null,
            restSeconds: 90,
          },
          {
            exerciseId: 2,
            isoDayOfWeek: 2,
            exerciseOrder: 2,
            setCount: 3,
            repetitionCount: 12,
            durationSeconds: null,
            restSeconds: 75,
          },
          {
            exerciseId: 3,
            isoDayOfWeek: 5,
            exerciseOrder: 1,
            setCount: 3,
            repetitionCount: 10,
            durationSeconds: null,
            restSeconds: 90,
          },
        ],
      },
      {
        id: 2,
        clientId: 7,
        trainerId: 3,
        name: 'Inicio en el gimnasio',
        goal: 'Familiarizarse con los movimientos básicos.',
        startsOn: monthStart,
        endsOn: null,
        exercises: [
          {
            exerciseId: 6,
            isoDayOfWeek: 3,
            exerciseOrder: 1,
            setCount: 1,
            repetitionCount: null,
            durationSeconds: 480,
            restSeconds: 0,
          },
        ],
      },
    ],
    nutritionPlans: [
      {
        id: 1,
        clientId: 5,
        nutritionistId: 4,
        mealSchedule: 'Desayuno — Avena con fruta.\nAlmuerzo — Arroz, legumbres y vegetales.',
        title: 'Hábitos para acompañar tu entrenamiento',
        guidance:
          'Planifica tus comidas con anticipación. Alterna frutas y vegetales de temporada y lleva agua al gimnasio.',
        allowedFoods: 'Frutas de temporada, vegetales, legumbres y cereales integrales.',
        restrictedFoods: 'Bebidas azucaradas y meriendas ultraprocesadas de consumo frecuente.',
        startsOn: monthStart,
        endsOn: null,
        status: 'ACTIVE',
      },
    ],
    measurements: [68.4, 67.9, 67.6].map((weightKg, index) => ({
      id: index + 1,
      clientId: 5,
      recordedById: 4,
      measuredOn: addDays(day, (index - 3) * 14),
      weightKg,
      heightCm: 165,
      bodyFatPercent: [28.5, 27.8, 27.1][index],
      muscleMassKg: [24.2, 24.5, 24.8][index],
      waistCm: [77, 76, 75.5][index],
    })),
  };
}
