import { Routes } from '@angular/router';
import { roleGuard } from './core/session';
import { Login } from './login';
import { Portal } from './portal';
import { Landing } from './public-pages';
import { Staff } from './staff';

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
    loadComponent: () => import('./administration').then((module) => module.Administration),
    title: 'Administración | AGDI',
    canActivate: [roleGuard],
    data: { roles: ['ADMIN'] },
  },
  {
    path: 'staff/training',
    component: Staff,
    title: 'Entrenamiento | AGDI',
    canActivate: [roleGuard],
    data: { roles: ['TRAINER'] },
  },
  {
    path: 'staff/nutrition',
    component: Staff,
    title: 'Nutrición | AGDI',
    canActivate: [roleGuard],
    data: { roles: ['NUTRITIONIST'] },
  },
  { path: '**', redirectTo: '' },
];
