import { Component, viewChild, inject, signal } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { ButtonDirective } from 'primeng/button';
import { Avatar } from '../component/avatar';
import { codeErrors, EmailCode } from '../component/email-code';
import { Timezone } from '../component/timezone';
import { Confirmation } from '../component/modal';
import { RequestState } from '../component/request-state';
import { AuthService } from '../service/auth.service';

@Component({
  selector: 'app-account',
  imports: [Confirmation, Avatar, ButtonDirective, Timezone, EmailCode],
  template: `
    <app-confirmation />
    <div class="page-head">
      <h1>Мой аккаунт</h1>
    </div>
    <div class="stack">
      <section class="panel">
        @if (auth.profile(); as profile) {
          <input
            hidden
            #file
            type="file"
            accept=".png,.jpg,.jpeg"
            (change)="upload(file.files?.[0]); file.value = ''"
          />
          <div class="identity" (dragover)="$event.preventDefault()" (drop)="drop($event)">
            <app-avatar [login]="profile.login" [avatarKey]="profile.avatarObjectKey" />
            <div class="info">
              <h2>{{ profile.login }}</h2>
              <span>{{ profile.email }}</span>
            </div>
            <div class="actions">
              <button type="button" class="soft" [disabled]="busy()" (click)="file.click()">
                <i class="pi pi-camera" aria-hidden="true"></i>
                {{ profile.avatarObjectKey ? 'Изменить фото' : 'Загрузить фото' }}
              </button>
              @if (profile.avatarObjectKey) {
                <button
                  type="button"
                  class="soft danger icon"
                  [disabled]="busy()"
                  (click)="removeAvatar()"
                  title="Удалить аватар"
                  aria-label="Удалить аватар"
                >
                  <i class="pi pi-trash" aria-hidden="true"></i>
                </button>
              }
            </div>
          </div>
          <small>PNG или JPEG до 5 МБ. Фото можно перетащить на аватар.</small>
          <div class="zone">
            <app-timezone [(value)]="timezone" [disabled]="busy()" (valueChange)="notice.set('')" />
            @if (timezone !== profile.timezone) {
              <p>
                <button pButton class="primary" type="button" [disabled]="busy()" (click)="save()">
                  <i class="pi pi-check" aria-hidden="true"></i> Сохранить
                </button>
              </p>
            }
          </div>
          <div class="zone reminders">
            <div>
              <strong id="reminder-label">Напоминания по почте</strong>
              <small id="reminder-hint"
                >Если к 15:00 по вашему времени занятие ещё не начато.</small
              >
            </div>
            @if (profile.emailVerified || profile.remindersEnabled) {
              <button
                type="button"
                role="switch"
                aria-labelledby="reminder-label"
                aria-describedby="reminder-hint"
                [attr.aria-checked]="profile.remindersEnabled"
                class="soft"
                [class.primary]="profile.remindersEnabled"
                [disabled]="busy()"
                (click)="setReminders(!profile.remindersEnabled)"
              >
                <i
                  [class]="profile.remindersEnabled ? 'pi pi-bell' : 'pi pi-bell-slash'"
                  aria-hidden="true"
                ></i>
                {{ profile.remindersEnabled ? 'Включены' : 'Выключены' }}
              </button>
            } @else if (sentAt()) {
              <app-email-code
                [email]="profile.email"
                [sentAt]="sentAt()"
                [busy]="busy()"
                (verify)="verifyEmail($event)"
                (resend)="sendCode()"
              />
            } @else {
              <small>Чтобы включить напоминания, сначала подтвердите почту.</small>
              <button type="button" class="soft" [disabled]="busy()" (click)="sendCode()">
                Получить код на почту
              </button>
            }
          </div>
        } @else if (busy()) {
          <p role="status">Загрузка профиля…</p>
        }
        @if (notice()) {
          <p class="notice" role="status">
            <i class="pi pi-check-circle" aria-hidden="true"></i> {{ notice() }}
          </p>
        }
        @if (error()) {
          <p role="alert">{{ error() }}</p>
        }
      </section>
      <section class="card session-card">
        <div>
          <strong>Выход и удаление</strong>
          <small>Удаление аккаунта нельзя отменить.</small>
        </div>
        <div class="actions">
          <button class="soft" type="button" [disabled]="busy()" (click)="auth.logout()">
            <i class="pi pi-sign-out" aria-hidden="true"></i> Выйти
          </button>
          <button class="soft danger" type="button" [disabled]="busy()" (click)="remove()">
            <i class="pi pi-trash" aria-hidden="true"></i> Удалить аккаунт
          </button>
        </div>
      </section>
    </div>
  `,
  styles: `
    :host {
      display: block;
      max-width: 660px;
      margin-inline: auto;
    }
    .identity {
      display: grid;
      grid-template-columns: auto minmax(0, 1fr);
      gap: 12px 22px;
      align-items: center;
      margin-bottom: 12px;
    }
    app-avatar {
      --avatar-size: 104px;
      grid-row: span 2;
      border-width: 2.5px;
      box-shadow: var(--hard);
    }
    .info h2 {
      font-size: 26px;
    }
    .info span {
      color: var(--muted);
    }
    .zone {
      margin-top: 26px;
      padding-top: 24px;
      border-top: 2px dashed var(--line);
    }
    .zone p {
      margin: 18px 0 0;
    }
    .reminders {
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 14px;
    }
    .reminders > div {
      flex: 1 1 280px;
    }
    .reminders small {
      display: block;
      margin-top: 4px;
    }
    app-email-code {
      width: 100%;
    }
    .session-card {
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 14px 20px;
      padding: 18px 20px;
    }
    .session-card strong {
      display: block;
    }
    @media (max-width: 480px) {
      app-avatar {
        --avatar-size: 72px;
        grid-row: auto;
      }
      .identity {
        gap: 14px;
      }
      .actions {
        grid-column: 1 / -1;
      }
      .actions .soft:first-child {
        flex: 1;
      }
    }
  `,
})
export class Account extends RequestState {
  private readonly confirmation = viewChild.required(Confirmation);
  readonly auth = inject(AuthService);
  protected readonly sentAt = signal(0);
  protected timezone = 'Europe/Moscow';

  constructor() {
    super();
    this.run(this.auth.me(), (profile) => (this.timezone = profile.timezone));
  }

  protected drop(event: DragEvent) {
    event.preventDefault();
    this.upload(event.dataTransfer?.files[0]);
  }

  protected upload(file?: File) {
    if (!file || this.busy()) return;
    this.notice.set('');
    if (file.size > 5 * 1024 * 1024)
      return this.error.set('Размер файла не должен превышать 5 МБ.');
    if (!['image/png', 'image/jpeg'].includes(file.type))
      return this.error.set('Выберите PNG или JPEG.');
    const request = from(this.prepareAvatar(file)).pipe(
      switchMap((image) => this.auth.uploadAvatar(image)),
    );
    this.run(request, () => this.notice.set('Аватар обновлён.'), {
      400: 'Не удалось прочитать фото. Выберите PNG или JPEG до 20 мегапикселей.',
      413: 'Размер файла не должен превышать 5 МБ.',
      503: 'Хранилище аватаров временно недоступно.',
    });
  }

  private async prepareAvatar(file: File) {
    const image = await createImageBitmap(file, { imageOrientation: 'from-image' }).catch(() => {
      throw { status: 400 };
    });
    try {
      const { width, height } = image;
      if (width > 8192 || height > 8192 || width * height > 20_000_000) throw { status: 400 };
      const side = Math.min(width, height);
      const canvas = document.createElement('canvas');
      canvas.width = canvas.height = 256;
      const context = canvas.getContext('2d')!;
      context.imageSmoothingQuality = 'high';
      context.drawImage(image, (width - side) / 2, (height - side) / 2, side, side, 0, 0, 256, 256);
      return await new Promise<File>((resolve, reject) =>
        canvas.toBlob(
          (blob) =>
            blob
              ? resolve(new File([blob], 'avatar.png', { type: 'image/png' }))
              : reject({ status: 400 }),
          'image/png',
        ),
      );
    } finally {
      image.close();
    }
  }

  protected async removeAvatar() {
    if (await this.confirmation().ask('Удалить аватар?', 'Удалить')) {
      this.run(this.auth.removeAvatar(), () => this.notice.set('Аватар удалён.'));
    }
  }

  protected sendCode() {
    this.run(this.auth.requestEmailCode(), () => this.sentAt.set(performance.now()), codeErrors);
  }

  protected verifyEmail(code: string) {
    this.run(this.auth.verifyEmail(code), () => this.notice.set('Почта подтверждена.'), codeErrors);
  }

  protected setReminders(enabled: boolean) {
    this.run(
      this.auth.updateReminders(enabled),
      (profile) => {
        this.notice.set(
          profile.remindersEnabled ? 'Напоминания включены.' : 'Напоминания выключены.',
        );
      },
      { 409: 'Сначала подтвердите почту.' },
    );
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

  protected async remove() {
    if (
      await this.confirmation().ask(
        'Удалить аккаунт и личные данные? Ваши экзамены перейдут другим участникам. Экзамены без других участников будут удалены. Отменить это действие нельзя.',
        'Удалить аккаунт',
      )
    ) {
      this.run(this.auth.deleteAccount(), () => this.auth.logout());
    }
  }
}
