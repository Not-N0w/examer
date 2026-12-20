import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { codeErrors, EmailCode } from '../component/email-code';
import { Avatar } from '../component/avatar';
import { Timezone } from '../component/timezone';
import { RequestState } from '../component/request-state';
import { AuthService } from '../service/auth.service';

@Component({
  selector: 'app-account',
  imports: [Avatar, ButtonDirective, RouterLink, Timezone, EmailCode],
  template: `
    <section class="panel">
      <h1>Мой аккаунт</h1>
      @if (auth.profile(); as profile) {
        <div class="identity">
          <app-avatar [login]="profile.login" [avatarKey]="profile.avatarObjectKey" />
          <div>
            <h2>{{ profile.login }}</h2>
            <span>{{ profile.email }}</span>
          </div>
        </div>
        <input hidden #file type="file" accept="image/png,image/jpeg" (change)="upload(file)" />
        <div class="actions">
          <button pButton type="button" class="primary" [disabled]="busy()" (click)="file.click()">
            {{ profile.avatarObjectKey ? 'Изменить аватар' : 'Загрузить аватар' }}
          </button>
          @if (profile.avatarObjectKey) {
            <button pButton type="button" [disabled]="busy()" (click)="removeAvatar()">
              Удалить аватар
            </button>
          }
        </div>
        <p><small>PNG или JPEG до 5 МБ. Фото обрежется по центру.</small></p>
        <section class="email">
          @if (profile.emailVerified) {
            <strong>Почта подтверждена</strong>
            <p>
              Если к 15:00 по вашему времени вы не начали ни одного занятия из плана на сегодня,
              напомним об этом по почте.
            </p>
          } @else if (sentAt()) {
            <app-email-code
              [email]="profile.email"
              [sentAt]="sentAt()"
              [busy]="busy()"
              (verify)="confirmEmail($event)"
              (resend)="sendCode()"
            />
          } @else {
            <p>
              Подтвердите почту, чтобы получать напоминания о занятиях после 15:00 по вашему
              времени.
            </p>
            <button type="button" pButton [disabled]="busy()" (click)="sendCode()">
              Получить код на почту
            </button>
          }
        </section>
        <app-timezone [(value)]="timezone" [disabled]="busy()" (valueChange)="notice.set('')" />
        @if (timezone !== profile.timezone) {
          <p>
            <button pButton class="primary" type="button" [disabled]="busy()" (click)="save()">
              Сохранить часовой пояс
            </button>
          </p>
        }
      } @else if (busy()) {
        <p role="status">Загрузка профиля…</p>
      }
      @if (notice()) {
        <p role="status">{{ notice() }}</p>
      }
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
      <div class="actions footer">
        <a routerLink="/">Мои экзамены</a>
        <button pButton type="button" [disabled]="busy()" (click)="auth.logout()">Выйти</button>
        <button class="delete" type="button" [disabled]="busy()" (click)="remove()">
          Удалить аккаунт
        </button>
      </div>
    </section>
  `,
  styles: `
    .panel {
      max-width: 580px;
      margin: auto;
    }
    .identity {
      display: flex;
      align-items: center;
      gap: 18px;
      margin: 24px 0;
    }
    app-avatar {
      --avatar-size: 96px;
    }
    .email {
      margin: 20px 0;
      padding-block: 18px;
      border-block: 2px dashed #d1d4db;
    }
    .email p {
      margin: 0 0 12px;
    }
    .footer {
      margin-top: 24px;
      padding-top: 20px;
      border-top: 2px dashed #d1d4db;
    }
    .delete {
      background: transparent;
      border: 0;
      color: #b51a36;
      text-decoration: underline;
    }
  `,
})
export class Account extends RequestState {
  readonly auth = inject(AuthService);
  protected readonly sentAt = signal(0);
  protected timezone = 'Europe/Moscow';

  constructor() {
    super();
    this.run(this.auth.me(), (profile) => (this.timezone = profile.timezone));
  }

  protected sendCode() {
    this.run(this.auth.requestEmailCode(), () => this.sentAt.set(Date.now()), codeErrors);
  }

  protected confirmEmail(code: string) {
    this.run(this.auth.verifyEmail(code), () => this.sentAt.set(0), codeErrors);
  }

  protected upload(input: HTMLInputElement) {
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    this.notice.set('');
    if (file.size > 5 * 1024 * 1024)
      return this.error.set('Размер файла не должен превышать 5 МБ.');
    if (!['image/png', 'image/jpeg'].includes(file.type))
      return this.error.set('Выберите PNG или JPEG.');
    this.run(this.auth.uploadAvatar(file), () => this.notice.set('Аватар обновлён.'), {
      400: 'Не удалось прочитать фото. Выберите PNG или JPEG до 20 мегапикселей.',
      413: 'Размер файла не должен превышать 5 МБ.',
      503: 'Хранилище аватаров временно недоступно.',
    });
  }

  protected removeAvatar() {
    if (confirm('Удалить аватар?')) {
      this.run(this.auth.removeAvatar(), () => this.notice.set('Аватар удалён.'));
    }
  }

  protected save() {
    this.run(
      this.auth.updateTimezone(this.timezone),
      () => {
        this.notice.set('Часовой пояс сохранён. Расписание обновлено.');
      },
      { 400: 'Выберите другой часовой пояс.' },
    );
  }

  protected remove() {
    if (
      confirm(
        'Удалить аккаунт и личные данные? Ваши экзамены перейдут другим участникам. Экзамены без других участников будут удалены. Отменить это действие нельзя.',
      )
    ) {
      this.run(this.auth.deleteAccount(), () => this.auth.logout());
    }
  }
}
