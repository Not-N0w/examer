import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { RequestState } from '../../component/request-state';
import { Timezone } from '../../component/timezone';
import { AuthService } from '../../service/auth.service';

@Component({
  selector: 'app-auth',
  imports: [
    FormsModule,
    RouterLink,
    RouterLinkActive,
    ButtonDirective,
    InputText,
    Timezone,
  ],
  templateUrl: './auth.html',
  styleUrl: './auth.css',
})
export class Auth extends RequestState {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute).snapshot;
  protected readonly register = this.route.routeConfig?.path === 'register';
  protected readonly next = this.route.queryParamMap.get('next') ?? '';
  protected login = '';
  protected email = '';
  protected timezone = 'Europe/Moscow';
  protected password = '';
  protected masked = true;

  protected submit() {
    this.login = this.login.trim();
    this.email = this.email.trim();
    if (!this.login || !this.password.trim()) {
      this.error.set('Введите логин и пароль.');
      return;
    }
    if (new TextEncoder().encode(this.password).length > 72) {
      this.error.set('Пароль слишком длинный. Максимум — 72 байта.');
      return;
    }
    const request = this.register
      ? this.auth.register(this.login, this.email, this.password, this.timezone)
      : this.auth.login(this.login, this.password);
    this.run(request, () => this.openApp(), {
      401: 'Неверный логин или пароль.',
      409: 'Логин или почта уже заняты.',
    });
  }

  private openApp() {
    const valid =
      /^\/(create|join(\/[a-f0-9]{32})?|exams\/\d+(\/(stats|session|cards\/\d+))?|stats|calendar|account)$/.test(
        this.next,
      );
    this.router.navigateByUrl(valid ? this.next : '/', { replaceUrl: true });
  }
}
