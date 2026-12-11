import { Route } from '@angular/router';
import { roleGuard } from '../../core/guards/role.guard';
import { Staff } from '../staff-portals/staff';

export const nutritionistPortalRoute: Route = {
  path: 'staff/nutrition',
  component: Staff,
  title: 'Nutrición | AGDI',
  canActivate: [roleGuard],
  data: { roles: ['NUTRITIONIST'] },
};
