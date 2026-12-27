import { Routes } from '@angular/router';
import { adminOnly, signedInOnly } from './core/auth';

export const routes: Routes = [
  {
    path: '',
    title: 'Dorma: student residences',
    loadComponent: () => import('./pages/home').then((m) => m.Home),
  },
  {
    path: 'residences/:id',
    title: 'Residence · Dorma',
    loadComponent: () => import('./pages/residence').then((m) => m.ResidencePage),
  },
  {
    path: 'sign-in',
    title: 'Sign in · Dorma',
    loadComponent: () => import('./pages/sign-in').then((m) => m.SignIn),
  },
  {
    path: 'register',
    title: 'Create an account · Dorma',
    loadComponent: () => import('./pages/register').then((m) => m.Register),
  },
  {
    path: 'my-reservation',
    title: 'My reservation · Dorma',
    canActivate: [signedInOnly],
    loadComponent: () => import('./pages/mine').then((m) => m.Mine),
  },
  {
    path: 'reservations',
    title: 'Reservations · Dorma',
    canActivate: [adminOnly],
    loadComponent: () => import('./pages/reservations').then((m) => m.Reservations),
  },
  {
    path: 'universities',
    title: 'Universities · Dorma',
    canActivate: [adminOnly],
    loadComponent: () => import('./pages/universities').then((m) => m.Universities),
  },
  {
    path: 'cleaning',
    title: 'Cleaning · Dorma',
    canActivate: [adminOnly],
    loadComponent: () => import('./pages/cleaning').then((m) => m.Cleaning),
  },
  {
    path: 'repairs',
    title: 'Repairs · Dorma',
    canActivate: [adminOnly],
    loadComponent: () => import('./pages/repairs').then((m) => m.Repairs),
  },
  {
    path: '**',
    title: 'Not found · Dorma',
    loadComponent: () => import('./pages/not-found').then((m) => m.NotFound),
  },
];
