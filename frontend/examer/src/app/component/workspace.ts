import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { AuthService } from '../service/auth.service';
import { catchError, EMPTY, exhaustMap, fromEvent, merge, timer } from 'rxjs';
import { Avatar } from './avatar';

@Component({
  imports: [RouterLink, RouterLinkActive, RouterOutlet, ButtonDirective, Avatar],
  template: `
    <div class="workspace">
      <header>
        <div class="wrap bar">
          <a routerLink="/" class="logo" aria-label="Examer — на главную">
            <span class="mark" aria-hidden="true">E</span>
            <span class="word">Examer</span>
          </a>
          @if (auth.signedIn) {
            <nav class="sections" aria-label="Разделы">
              <a
                routerLink="/"
                routerLinkActive="current"
                ariaCurrentWhenActive="page"
                [routerLinkActiveOptions]="{ exact: true }"
              >
                <i class="pi pi-book" aria-hidden="true"></i><span>Экзамены</span>
              </a>
              <a routerLink="/calendar" routerLinkActive="current" ariaCurrentWhenActive="page">
                <i class="pi pi-calendar" aria-hidden="true"></i><span>Календарь</span>
              </a>
              <a routerLink="/stats" routerLinkActive="current" ariaCurrentWhenActive="page">
                <i class="pi pi-chart-bar" aria-hidden="true"></i><span>Статистика</span>
              </a>
            </nav>
            <a
              class="account"
              routerLink="/account"
              routerLinkActive="current"
              ariaCurrentWhenActive="page"
              title="Мой аккаунт"
            >
              @if (auth.profile(); as user) {
                <app-avatar [login]="user.login" [avatarKey]="user.avatarObjectKey" />
                <span>{{ user.login }}</span>
              } @else {
                <i class="pi pi-user" aria-hidden="true"></i><span>Аккаунт</span>
              }
            </a>
          } @else {
            <nav class="guest">
              <a routerLink="/login" class="login">Войти</a>
              <a routerLink="/register" pButton class="primary">Регистрация</a>
            </nav>
          }
        </div>
      </header>
      <main class="wrap"><router-outlet /></main>
    </div>
  `,
  styles: `
    header {
      position: sticky;
      top: 0;
      z-index: 20;
      margin-bottom: clamp(22px, 4vw, 44px);
      background: var(--surface);
      border-bottom: 2px solid var(--ink);
    }
    .bar,
    nav,
    a {
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .bar {
      min-height: 66px;
      gap: clamp(10px, 3vw, 28px);
    }
    a {
      color: inherit;
      text-decoration: none;
      font-weight: 750;
    }
    .logo {
      gap: 10px;
      margin-right: auto;
      font-size: 24px;
      font-weight: 800;
      letter-spacing: -0.045em;
    }
    .mark {
      display: grid;
      place-items: center;
      width: 32px;
      height: 32px;
      border: 2px solid var(--ink);
      border-radius: 10px;
      background: var(--green);
      box-shadow: var(--hard-sm);
      rotate: -6deg;
      font-size: 18px;
      letter-spacing: 0;
    }
    .sections {
      margin-right: auto;
      gap: 4px;
    }
    .sections a,
    .account,
    .login {
      padding: 7px 13px;
      border: 2px solid transparent;
      border-radius: 11px;
      transition: background 120ms;
    }
    .sections a:hover,
    .account:hover,
    .login:hover {
      background: var(--sunken);
    }
    .sections a.current,
    .account.current {
      border-color: var(--ink);
      background: var(--yellow);
    }
    .sections i {
      font-size: 15px;
    }
    .account span {
      max-width: min(32vw, 170px);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .account app-avatar {
      --avatar-size: 30px;
    }
    .guest {
      gap: 10px;
    }
    .guest a.p-button {
      min-height: 42px;
    }

    @media (max-width: 760px) {
      .bar {
        min-height: 58px;
      }
      .logo {
        font-size: 21px;
      }
      .mark {
        width: 28px;
        height: 28px;
        font-size: 16px;
      }
      .sections {
        position: fixed;
        inset: auto 0 0 0;
        z-index: 30;
        display: grid;
        grid-template-columns: repeat(3, 1fr);
        gap: 0;
        margin: 0;
        padding-bottom: env(safe-area-inset-bottom, 0px);
        background: var(--surface);
        border-top: 2px solid var(--ink);
      }
      .sections a {
        flex-direction: column;
        gap: 2px;
        padding: 9px 4px 8px;
        border: 0;
        border-radius: 0;
        font-size: 12.5px;
      }
      .sections a + a {
        border-left: 1.5px solid var(--line);
      }
      .sections a.current {
        background: var(--yellow);
      }
      .sections i {
        font-size: 19px;
      }
      .account span {
        display: none;
      }
      .account {
        padding: 3px;
        border-radius: 50%;
      }
      .account.current {
        background: var(--yellow);
      }
    }
  `,
})
export class Workspace {
  protected readonly auth = inject(AuthService);
  constructor() {
    if (this.auth.signedIn) {
      merge(timer(0, 30000), fromEvent(window, 'focus'))
        .pipe(
          exhaustMap(() => this.auth.me(true).pipe(catchError(() => EMPTY))),
          takeUntilDestroyed(),
        )
        .subscribe();
    }
  }
}
