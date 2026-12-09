import { Routes } from '@angular/router';
import { Administration } from './administration';
import { Landing, Portal } from './public-pages';

export const routes: Routes = [
  { path: '', component: Landing, title: 'Vida Fitness' },
  { path: 'portal', component: Portal, title: 'Portal del cliente | Vida Fitness' },
  { path: 'admin', component: Administration, title: 'Administración | AGDI' },
  { path: '**', redirectTo: '' },
];
