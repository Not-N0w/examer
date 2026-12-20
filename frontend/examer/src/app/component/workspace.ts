import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink, RouterOutlet } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { AuthService } from '../service/auth.service';
import { Avatar } from './avatar';

@Component({
  imports: [RouterLink, RouterOutlet, ButtonDirective, Avatar],
  template: `
    <div class="workspace">
      <header>
        <a routerLink="/" class="logo">Examer</a>
        @if (auth.signedIn) {
          <nav class="sections">
            <a routerLink="/">Экзамены</a>
            <a routerLink="/calendar">Календарь</a>
            <a routerLink="/stats">Статистика</a>
          </nav>
          <a class="account" routerLink="/account" title="Мой аккаунт">
            @if (auth.profile(); as user) {
              <app-avatar [login]="user.login" [avatarKey]="user.avatarObjectKey" />
              <span>{{ user.login }}</span>
            } @else {
              Аккаунт
            }
          </a>
        } @else {
          <nav>
            <a routerLink="/login">Войти</a>
            <a routerLink="/register" pButton>Регистрация</a>
          </nav>
        }
      </header>
      <main><router-outlet /></main>
    </div>
  `,
  styles: `
    header,
    nav,
    a {
      display: flex;
      align-items: center;
      gap: 9px;
    }
    header {
      flex-wrap: wrap;
      justify-content: space-between;
      padding: 22px 0;
      margin-bottom: clamp(18px, 5vw, 58px);
    }
    a {
      color: inherit;
      text-decoration: none;
      font-weight: 800;
    }
    .sections a,
    .account,
    nav a:not(.p-button) {
      padding: 8px 10px;
      border-radius: 10px;
    }
    .sections a:hover,
    .account:hover,
    nav a:not(.p-button):hover {
      background: #e7eaf0;
    }
    .account span {
      max-width: min(32vw, 190px);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    nav {
      gap: clamp(2px, 1vw, 14px);
    }
    .logo {
      font-size: 30px;
      letter-spacing: -0.05em;
    }
    @media (max-width: 800px) {
      .sections {
        order: 1;
        width: 100%;
        flex-wrap: wrap;
        padding-top: 10px;
      }
    }
    @media (max-width: 520px) {
      .sections a {
        padding-inline: 5px;
      }
      .logo {
        font-size: 22px;
      }
      nav,
      .account {
        font-size: 14px;
      }
      nav a.p-button {
        min-height: 36px;
        padding: 6px 9px;
        font-size: inherit;
      }
    }
  `,
})
export class Workspace {
  protected readonly auth = inject(AuthService);
  constructor() {
    if (this.auth.signedIn) {
      this.auth
        .me()
        .pipe(takeUntilDestroyed())
        .subscribe({ error: () => {} });
    }
  }
}
