import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from '../models/models';
import { homeFor, SessionStore } from '../services/session';

export const roleGuard: CanActivateFn = (route) => {
  const session = inject(SessionStore).current();
  const router = inject(Router);
  const roles = route.data['roles'] as Role[];
  if (!session) return router.createUrlTree(['/login']);
  return roles.includes(session.role) || router.createUrlTree([homeFor(session.role)]);
};
