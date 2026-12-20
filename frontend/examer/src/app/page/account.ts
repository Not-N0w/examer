import { Component, viewChild, inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { Avatar } from '../component/avatar';
import { Timezone } from '../component/timezone';
import { Confirmation } from '../component/modal';
import { RequestState } from '../component/request-state';
import { AuthService } from '../service/auth.service';

@Component({
  selector: 'app-account',
  imports: [Confirmation, Avatar, ButtonDirective, RouterLink, Timezone],
  template: `
    <app-confirmation />
    <section class="panel">
      <div class="toolbar">
        <h1>Мой аккаунт</h1>
        <a class="soft" routerLink="/"><i class="pi pi-arrow-left"></i> К экзаменам</a>
      </div>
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
              <i class="pi pi-camera"></i>
              {{ profile.avatarObjectKey ? 'Изменить фото' : 'Загрузить фото' }}
            </button>
            @if (profile.avatarObjectKey) {
              <button
                type="button"
                class="soft danger"
                [disabled]="busy()"
                (click)="removeAvatar()"
                title="Удалить аватар"
                aria-label="Удалить аватар"
              >
                <i class="pi pi-trash"></i>
              </button>
            }
          </div>
        </div>
        <small>PNG или JPEG до 5 МБ. Фото можно перетащить на аватар.</small>
        <app-timezone [(value)]="timezone" [disabled]="busy()" (valueChange)="notice.set('')" />
        @if (timezone !== profile.timezone) {
          <p>
            <button pButton class="primary" type="button" [disabled]="busy()" (click)="save()">
              <i class="pi pi-check"></i> Сохранить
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
      <footer>
        <button class="soft" type="button" [disabled]="busy()" (click)="auth.logout()">
          <i class="pi pi-sign-out"></i> Выйти
        </button>
        <button class="soft danger" type="button" [disabled]="busy()" (click)="remove()">
          <i class="pi pi-trash"></i> Удалить аккаунт
        </button>
      </footer>
    </section>
  `,
  styles: `
    .panel {
      max-width: 640px;
      margin: auto;
    }
    .toolbar {
      padding-bottom: 20px;
      border-bottom: 1px solid #d5d8de;
    }
    .toolbar h1 {
      font-size: clamp(26px, 4vw, 32px);
    }
    .identity {
      display: grid;
      grid-template-columns: auto minmax(0, 1fr);
      gap: 12px 20px;
      align-items: center;
      margin-bottom: 12px;
    }
    app-avatar {
      --avatar-size: 104px;
      grid-row: span 2;
    }
    .info span {
      color: #586175;
    }
    .actions {
      gap: 8px;
    }
    app-timezone {
      margin-top: 24px;
    }
    footer {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      margin-top: 26px;
      padding-top: 20px;
      border-top: 1px solid #d5d8de;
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
      footer {
        gap: 8px;
      }
      footer .soft {
        padding-inline: 9px;
      }
    }
  `,
})
export class Account extends RequestState {
  private readonly confirmation = viewChild.required(Confirmation);
  readonly auth = inject(AuthService);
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
