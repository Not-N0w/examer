import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { catchError, of, throwError } from 'rxjs';
import { GradeForm } from '../component/grade-form';
import { RequestState } from '../component/request-state';
import { Session, StudyService } from '../service/study.service';

@Component({
  imports: [RouterLink, ButtonDirective, DatePipe, GradeForm],
  template: `
    <a class="back" [routerLink]="['/exams', id]">← К экзамену</a>
    <div class="toolbar">
      <h1>Занятие на сегодня</h1>
      <a routerLink="/calendar">Календарь</a>
    </div>
    <section class="panel">
      @if (error()) {
        <p role="alert">{{ error() }}</p>
        <div class="actions">
          <button pButton [disabled]="busy()" (click)="load()">Обновить</button>
          <button pButton [disabled]="busy()" (click)="start()">Начать или продолжить</button>
        </div>
      } @else if (session(); as s) {
        <div class="toolbar">
          <strong
            >{{ s.day | date: 'dd.MM.yyyy' }} · Новых — {{ s.newCards }} · На повторение —
            {{ s.reviewCards }}</strong
          >
          @if (!s.done) {
            <span class="badge">Шаг {{ s.stepNumber }} из {{ s.totalSteps }}</span>
          }
        </div>
        @if (s.done) {
          <h2>Занятие завершено</h2>
          <p><a [routerLink]="['/exams', id, 'stats']">Посмотреть результаты</a></p>
        } @else if (s.card; as card) {
          <p>
            {{
              s.phase === 'LEARN'
                ? 'Изучение'
                : s.phase === 'REVIEW'
                  ? 'Повторение'
                  : 'Самопроверка'
            }}
          </p>
          <h2>{{ card.question }}</h2>
          @if (s.phase === 'LEARN' || revealed()) {
            <p class="text">{{ card.answer }}</p>
            @if (s.phase === 'LEARN') {
              <button pButton class="primary" [disabled]="busy()" (click)="advance()">
                Изучено
              </button>
            } @else {
              <app-grade-form [busy]="busy()" (graded)="advance($event)" />
            }
            <p><a [routerLink]="['/exams', id, 'cards', card.id]">Заметки и прогресс</a></p>
          } @else {
            <p>Вспомните ответ и сравните его с карточкой.</p>
            <button pButton class="primary" (click)="revealed.set(true)">Показать ответ</button>
          }
        }
      } @else if (busy()) {
        <p>Загрузка занятия…</p>
      } @else {
        <p>В занятие войдут карточки из плана на сегодня.</p>
        <button pButton class="primary" (click)="start()">Начать занятие</button>
      }
    </section>
  `,
})
export class SessionPage extends RequestState {
  private readonly study = inject(StudyService);
  protected readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
  protected readonly session = signal<Session | null>(null);
  protected readonly revealed = signal(false);

  constructor() {
    super();
    this.load();
  }

  private readonly show = (session: Session | null) => {
    this.revealed.set(false);
    this.session.set(session);
  };

  protected load() {
    const request = this.study
      .session(this.id)
      .pipe(
        catchError((err: HttpErrorResponse) =>
          err.status === 404 ? of(null) : throwError(() => err),
        ),
      );
    this.run(request, this.show, {
      409: 'Занятие недоступно или карточки изменились. Попробуйте продолжить занятие.',
    });
  }

  protected start() {
    this.run(this.study.start(this.id), this.show, {
      404: 'На сегодня нет запланированных карточек по этому экзамену.',
      409: 'Занятие уже завершено или сегодня недоступно.',
    });
  }

  protected advance(grade?: number) {
    const step = this.session()?.stepId;
    if (step == null) return;
    this.run(this.study.advance(this.id, step, grade), this.show, {
      409: 'Текущий шаг изменился. Обновите занятие.',
    });
  }
}
