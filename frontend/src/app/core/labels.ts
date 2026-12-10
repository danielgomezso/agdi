import { today } from './dates';
import {
  Billing,
  ChangeRequest,
  MembershipStatus,
  NutritionStatus,
  OverdueOverride,
  PaymentMethod,
  PaymentStatus,
  Reservation,
  ReviewStatus,
  Role,
} from './models';

export const roleLabels: Record<Role, string> = {
  ADMIN: 'Administración',
  TRAINER: 'Entrenamiento',
  NUTRITIONIST: 'Nutrición',
  CLIENT: 'Portal del cliente',
};

export const membershipLabels: Record<MembershipStatus, string> = {
  ACTIVE: 'Al día',
  OVERDUE: 'Morosa',
  INACTIVE: 'Inactiva',
};

export const requestLabels: Record<ReviewStatus, string> = {
  PENDING: 'Pendiente',
  APPROVED: 'Aprobada',
  REJECTED: 'Rechazada',
};

export const reservationLabels: Record<Reservation['status'], string> = {
  BOOKED: 'Confirmada',
  CANCELLED: 'Cancelada',
  ATTENDED: 'Asistida',
  NO_SHOW: 'Ausencia',
};

export const paymentLabels: Record<PaymentStatus, string> = {
  PENDING: 'Pendiente',
  PAID: 'Pagado',
  OVERDUE: 'Vencido',
  CANCELLED: 'Anulado',
};

export const nutritionLabels: Record<NutritionStatus, string> = {
  DRAFT: 'Borrador',
  ACTIVE: 'Activo',
  ARCHIVED: 'Archivado',
};

export const paymentMethods: { value: PaymentMethod; label: string }[] = [
  { value: 'CASH', label: 'Efectivo' },
  { value: 'CARD', label: 'Tarjeta' },
  { value: 'BANK_TRANSFER', label: 'Transferencia bancaria' },
  { value: 'SINPE_MOBILE', label: 'SINPE Móvil' },
];

export const overdueModes: { value: OverdueOverride; label: string }[] = [
  { value: 'AUTOMATIC', label: 'Según morosidad' },
  { value: 'WAIVED', label: 'Permitir reservas' },
  { value: 'ENFORCED', label: 'Restringir reservas' },
];

export const weekdays = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];

export function requestTitle(request: ChangeRequest): string {
  return request.type === 'BRANCH' ? 'Cambio de sede' : 'Cambio de plan';
}

export function formatAmount(amount: number, currency: string): string {
  return new Intl.NumberFormat('es-CR', { style: 'currency', currency }).format(amount);
}

export function coveredThisMonth(billing: Billing): boolean {
  const monthStart = `${billing.gracePeriodEndsOn.slice(0, 7)}-01`;
  const date = today();
  return billing.payments.some(
    (payment) =>
      payment.startsOn <= date &&
      payment.status === 'PAID' &&
      (payment.startsOn >= monthStart || payment.endsOn >= billing.gracePeriodEndsOn),
  );
}
