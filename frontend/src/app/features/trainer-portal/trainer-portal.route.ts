import { Route } from '@angular/router';
import { roleGuard } from '../../core/guards/role.guard';
import { Staff } from '../staff-portals/staff';

export const trainerPortalRoute: Route = {
  path: 'staff/training',
  component: Staff,
  title: 'Entrenamiento | AGDI',
  canActivate: [roleGuard],
  data: { roles: ['TRAINER'] },
};
