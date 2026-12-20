import { inject } from '@angular/core';
import { CanActivateFn, Route, Router, Routes } from '@angular/router';
import { Entry } from './component/entry';
import { AuthService } from './service/auth.service';

const loadAuth = () => import('./page/auth/auth').then((m) => m.Auth);
const loadForm = () => import('./page/exam-form/exam-form').then((m) => m.ExamForm);
const loadStats = () => import('./page/stats').then((m) => m.Stats);
const signedIn: CanActivateFn = (_, state) =>
  inject(AuthService).signedIn ||
  inject(Router).createUrlTree(['/login'], { queryParams: { next: state.url } });

function page(path: string, title: string, loadComponent: Route['loadComponent']): Route {
  return { path, title: title + ' · Examer', canActivate: [signedIn], loadComponent };
}

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./component/workspace').then((m) => m.Workspace),
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () => import('./page/home/home').then((m) => m.Home),
        title: 'Examer',
      },
      page('account', 'Аккаунт', () => import('./page/account').then((m) => m.Account)),
      page('create', 'Новый экзамен', loadForm),
      page('join', 'Приглашение', loadForm),
      page('join/:code', 'Приглашение', loadForm),
      page('calendar', 'Календарь', () => import('./page/calendar').then((m) => m.Calendar)),
      page('stats', 'Статистика', loadStats),
      page('exams/:id/stats', 'Статистика экзамена', loadStats),
      page('exams/:id/session', 'Занятие', () =>
        import('./page/session').then((m) => m.SessionPage),
      ),
      page('exams/:id/cards/:cardId', 'Карточка', () =>
        import('./page/card').then((m) => m.CardPage),
      ),
      page('exams/:id', 'Экзамен', () => import('./page/exam/exam').then((m) => m.ExamPage)),
    ],
  },
  {
    path: '',
    component: Entry,
    children: [
      { path: 'login', loadComponent: loadAuth, title: 'Вход · Examer' },
      { path: 'register', loadComponent: loadAuth, title: 'Регистрация · Examer' },
    ],
  },
  { path: '**', redirectTo: '' },
];
