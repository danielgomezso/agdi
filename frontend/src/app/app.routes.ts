import { Routes } from '@angular/router';
import { roleGuard } from './core/guards/role.guard';
import { Login } from './features/auth/login';
import { Portal } from './features/client-portal/portal';
import { Landing } from './features/landing/public-pages';
import { trainerPortalRoute } from './features/trainer-portal/trainer-portal.route';
import { nutritionistPortalRoute } from './features/nutritionist-portal/nutritionist-portal.route';

export const routes: Routes = [
  { path: '', component: Landing, title: 'Vida Fitness' },
  { path: 'login', component: Login, title: 'Acceso | Vida Fitness' },
  {
    path: 'register',
    component: Login,
    title: 'Registro | Vida Fitness',
    data: { registering: true },
  },
  {
    path: 'portal',
    component: Portal,
    title: 'Portal del cliente | Vida Fitness',
    canActivate: [roleGuard],
    data: { roles: ['CLIENT'] },
  },
  {
    path: 'admin',
    loadComponent: () => import('./features/admin-panel/administration').then((module) => module.Administration),
    title: 'Administración | AGDI',
    canActivate: [roleGuard],
    data: { roles: ['ADMIN'] },
  },
  trainerPortalRoute,
  nutritionistPortalRoute,
  { path: '**', redirectTo: '' },
];
