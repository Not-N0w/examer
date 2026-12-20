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
      <h1>Мой аккаунт</h1>
      @if (auth.profile(); as profile) {
        <div class="identity" (dragover)="$event.preventDefault()" (drop)="drop($event)">
          <app-avatar [login]="profile.login" [avatarKey]="profile.avatarObjectKey" />
          <div>
            <h2>{{ profile.login }}</h2>
            <span>{{ profile.email }}</span>
          </div>
        </div>
        <input
          hidden
          #file
          type="file"
          accept=".png,.jpg,.jpeg"
          (change)="upload(file.files?.[0]); file.value = ''"
        />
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
        <p><small>Выберите PNG или JPEG до 5 МБ или перетащите фото на аватар.</small></p>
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
