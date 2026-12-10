export type Role = 'ADMIN' | 'TRAINER' | 'NUTRITIONIST' | 'CLIENT';
export type StaffRole = 'TRAINER' | 'NUTRITIONIST';

export interface LoginInput {
  email: string;
  password: string;
}

export interface PersonInput {
  firstName: string;
  lastName: string;
  birthDate: string;
}

export interface StaffInput extends LoginInput {
  firstName: string;
  lastName: string;
  role: StaffRole;
  branchIds: number[];
}

export interface Registration extends LoginInput, PersonInput {
  branchId: number;
  packageId: number;
}

export interface Token {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  role: Role;
}

export interface Profile {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
  branchId: number | null;
  branchIds: number[];
  birthDate: string | null;
  age: number | null;
  joinedOn: string | null;
}

export interface Schedule {
  isoDayOfWeek: number;
  opensAt: string;
  closesAt: string;
}

export interface Branch {
  id: number;
  name: string;
  address: string;
  phone: string;
  timeZone: string;
  status: 'OPEN' | 'CLOSED';
  exceptionallyClosed: boolean;
  slotCapacity: number;
  schedules: Schedule[];
  mapsUrl?: string | null;
}

export interface BranchInput {
  name: string;
  address: string;
  phone: string;
  timeZone: string;
  mapsUrl: string;
  exceptionallyClosed: boolean;
  availability: { slotCapacity: number; schedules: Schedule[] };
}

export interface StaffAccount {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  role: StaffRole;
  branchIds: number[];
  enabled: boolean;
}

export interface MembershipSummary {
  clientId: number;
  branchId: number | null;
  packageId: number;
  status: MembershipStatus;
}

export interface MonthlyReport {
  memberships: MembershipSummary[];
  income: Record<string, number>;
  occupied: Booking[];
}

export interface LandingEntry {
  key: string;
  value: string;
}

export interface MembershipPackage {
  id: number;
  name: string;
  description: string;
  durationDays: number;
  price: number;
  currencyCode: string;
}

export interface LandingTheme {
  accent: string;
  dark: string;
  light: string;
}

export interface LandingContent {
  gymName: string;
  hero: { title: string; description: string };
  heroImages?: string | null;
  theme?: { [Key in keyof LandingTheme]: string | null } | null;
  about: { title: string; description: string };
  buttons: { plans: string; branches: string; portal: string };
  demoNotice: string;
  benefits?: string | null;
  story?: {
    mission: string | null;
    vision: string | null;
    values: string | null;
    team: string | null;
  };
  contact?: { email: string | null; instagramUrl: string | null; facebookUrl: string | null };
}

export type MembershipStatus = 'ACTIVE' | 'OVERDUE' | 'INACTIVE';
export type OverdueOverride = 'AUTOMATIC' | 'WAIVED' | 'ENFORCED';
export type PaymentMethod = 'CASH' | 'CARD' | 'BANK_TRANSFER' | 'SINPE_MOBILE';
export type PaymentStatus = 'PENDING' | 'PAID' | 'OVERDUE' | 'CANCELLED';

export interface Payment {
  id: number;
  packageId: number;
  startsOn: string;
  endsOn: string;
  dueOn: string;
  amountDue: number;
  currencyCode: string;
  status: PaymentStatus;
  paidOn: string | null;
  method: PaymentMethod | null;
}

export interface Billing {
  clientId: number;
  packageId: number;
  status: MembershipStatus;
  override: OverdueOverride;
  restricted: boolean;
  gracePeriodEndsOn: string;
  payments: Payment[];
}

export interface Booking {
  branchId: number;
  date: string;
  startsAt: string;
}

export interface Slot extends Omit<Booking, 'branchId'> {
  endsAt: string;
  capacity: number;
  remaining: number;
}

export interface SlotWeek {
  branchId: number;
  weekStartsOn: string;
  weekEndsOn: string;
  slots: Slot[];
}

export interface Reservation extends Booking {
  id: number;
  endsAt: string;
  status: 'BOOKED' | 'CANCELLED' | 'ATTENDED' | 'NO_SHOW';
}

export type RequestType = 'BRANCH' | 'MEMBERSHIP';
export type ReviewStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface ChangeInput {
  type: RequestType;
  targetId: number;
  details: string;
}

export interface ChangeRequest extends ChangeInput {
  id: number;
  clientId: number;
  requestedOn: string;
  status: ReviewStatus;
  reviewedById: number | null;
  reviewedOn: string | null;
  reviewNotes: string | null;
}

export interface ExerciseInput {
  name: string;
  muscleGroup: string;
  equipment: string;
  instructions: string;
}

export interface Exercise extends ExerciseInput {
  id: number;
}

export interface StaffClient {
  id: number;
  firstName: string;
  lastName: string;
  age: number | null;
  weightKg: number | null;
  heightCm: number | null;
}

export interface StaffShift {
  id: number;
  staffId: number;
  branchId: number;
  workedOn: string;
  checkedInAt: string;
  checkedOutAt: string | null;
  workedSeconds: number | null;
}

export interface StaffAttendanceReport {
  shifts: StaffShift[];
  totals: { staffId: number; firstName: string; lastName: string }[];
}

export interface ExerciseAssignment {
  exerciseId: number;
  isoDayOfWeek: number;
  exerciseOrder: number;
  setCount: number;
  repetitionCount: number | null;
  durationSeconds: number | null;
  restSeconds: number;
}

export interface RoutineInput {
  name: string;
  goal: string;
  startsOn: string;
  endsOn: string | null;
  exercises: ExerciseAssignment[];
}

export interface Routine extends RoutineInput {
  id: number;
  clientId: number;
  trainerId: number;
}

export interface TrainingRuleInput {
  title: string;
  instructions: string;
  setRestSeconds?: number | null;
  exerciseRestSeconds?: number | null;
}

export interface TrainingRule extends TrainingRuleInput {
  code: string;
}

export interface PersonalRoutineDay {
  isoDayOfWeek: number;
  exercises: string;
}

export type NutritionStatus = 'DRAFT' | 'ACTIVE' | 'ARCHIVED';

export interface NutritionInput {
  title: string;
  guidance: string;
  mealSchedule?: string | null;
  allowedFoods?: string | null;
  restrictedFoods?: string | null;
  startsOn: string;
  endsOn: string | null;
  status: NutritionStatus;
}

export interface NutritionPlan extends NutritionInput {
  id: number;
  clientId: number;
  nutritionistId: number;
}

export interface NutritionAccess {
  globalEnabled: boolean;
  clientEnabled: boolean;
  enabled: boolean;
  clientOverride: boolean | null;
}

export interface MeasurementInput {
  measuredOn: string;
  weightKg: number;
  heightCm: number;
  muscleMassKg: number | null;
  musclePercent?: number | null;
  bodyFatPercent?: number | null;
  waistCm?: number | null;
}

export interface Measurement extends MeasurementInput {
  id: number;
  recordedById: number;
  bodyFatPercent: number | null;
  waistCm: number | null;
}
