import { HttpClient, HttpInterceptorFn } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import {
  catchError,
  finalize,
  Observable,
  of,
  shareReplay,
  switchMap,
  tap,
  throwError,
} from 'rxjs';

export interface Profile {
  login: string;
  email: string;
  emailVerified: boolean;
  serverTime: string;
  timeOffsetMs: number;
  remindersEnabled: boolean;
  timezone: string;
  avatarObjectKey: string | null;
}

interface Tokens {
  accessToken: string;
  refreshToken: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly current = signal<Profile | null>(null);
  readonly profile = this.current.asReadonly();
  private loading?: Observable<Profile>;
  private readonly baseline = signal(0);
  readonly timezone = computed(() => this.profile()?.timezone ?? 'Europe/Moscow');
  private readonly saveProfile = tap<Profile>((profile) => {
    this.baseline.set(Date.parse(profile.serverTime) - performance.now());
    this.current.set(profile);
  });
  readonly today = computed(() =>
    this.profile()
      ? new Intl.DateTimeFormat('sv-SE', { timeZone: this.timezone() }).format(this.now())
      : '',
  );

  readonly studyTime = computed(() => {
    const profile = this.profile();
    return profile ? this.today() + '/' + profile.timeOffsetMs + '/' + profile.timezone : '';
  });

  now() {
    return this.baseline() + performance.now();
  }

  private readonly dateFormat = computed(
    () =>
      new Intl.DateTimeFormat('ru-RU', {
        timeZone: this.timezone(),
        dateStyle: 'short',
        timeStyle: 'short',
      }),
  );

  formatDate(instant: string) {
    return this.dateFormat().format(new Date(instant));
  }

  get signedIn() {
    return !!sessionStorage.getItem('accessToken');
  }

  login(login: string, password: string) {
    return this.authenticate('login', { login, password });
  }

  requestRegistrationCode(login: string, email: string) {
    return this.http.post<void>('/api/auth/public/register/code', { login, email });
  }

  register(
    login: string,
    email: string,
    password: string,
    timezone: string,
    code: string,
    remindersEnabled: boolean,
  ) {
    return this.authenticate('register', {
      login,
      email,
      password,
      timezone,
      code,
      remindersEnabled,
    });
  }

  requestEmailCode() {
    return this.http.post<void>('/api/auth/me/email/code', {});
  }

  verifyEmail(code: string) {
    return this.http.post<Profile>('/api/auth/me/email/verify', { code }).pipe(this.saveProfile);
  }

  refresh() {
    const refreshToken = sessionStorage.getItem('refreshToken');
    return this.authenticate('refresh', { refreshToken }).pipe(
      tap({
        error: ({ status }) => {
          if (status === 401 || status === 400) this.logout();
        },
      }),
    );
  }

  me(refresh = false): Observable<Profile> {
    const profile = this.current();
    if (profile && !refresh) return of(profile);
    return (this.loading ??= this.http.get<Profile>('/api/auth/me').pipe(
      this.saveProfile,
      finalize(() => (this.loading = undefined)),
      shareReplay({ bufferSize: 1, refCount: true }),
    ));
  }

  updateReminders(enabled: boolean) {
    return this.http.patch<Profile>('/api/auth/me/reminders', { enabled }).pipe(this.saveProfile);
  }

  updateTimezone(timezone: string) {
    return this.http.patch<Profile>('/api/auth/me/timezone', { timezone }).pipe(this.saveProfile);
  }

  uploadAvatar(file: File) {
    const data = new FormData();
    data.append('file', file);
    return this.http.post<Profile>('/api/auth/me/avatar', data).pipe(this.saveProfile);
  }

  removeAvatar() {
    return this.http.delete<Profile>('/api/auth/me/avatar').pipe(this.saveProfile);
  }

  deleteAccount() {
    return this.http.delete<void>('/api/auth/me');
  }

  logout() {
    this.current.set(null);
    this.loading = undefined;
    sessionStorage.removeItem('accessToken');
    sessionStorage.removeItem('refreshToken');
    this.router.navigateByUrl('/login', { replaceUrl: true });
  }

  private authenticate(action: string, body: object) {
    return this.http.post<Tokens>('/api/auth/public/' + action, body).pipe(
      tap(({ accessToken, refreshToken }) => {
        if (action !== 'refresh') this.current.set(null);
        sessionStorage.setItem('accessToken', accessToken);
        sessionStorage.setItem('refreshToken', refreshToken);
      }),
    );
  }
}

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const token = sessionStorage.getItem('accessToken');
  if (!token || !request.url.startsWith('/api/') || request.url.startsWith('/api/auth/public/')) {
    return next(request);
  }

  const auth = inject(AuthService);
  const send = (accessToken: string) =>
    next(request.clone({ setHeaders: { Authorization: 'Bearer ' + accessToken } }));

  return send(token).pipe(
    catchError((error) => {
      if (error.status !== 401) return throwError(() => error);
      return auth.refresh().pipe(switchMap(({ accessToken }) => send(accessToken)));
    }),
  );
};
