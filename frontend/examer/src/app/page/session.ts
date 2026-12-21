import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { catchError, of, throwError } from 'rxjs';
import { CardNotes } from '../component/card-notes';
import { GradeForm } from '../component/grade-form';
import { RequestState } from '../component/request-state';
import { Session, StudyService } from '../service/study.service';

@Component({
  imports: [RouterLink, ButtonDirective, DatePipe, GradeForm, CardNotes, NgTemplateOutlet],
  styles: `
    :host {
      display: block;
      max-width: 780px;
      margin-inline: auto;
    }
    .topline {
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 8px 16px;
      color: var(--muted);
      font-size: 15px;
      font-weight: 650;
    }
    .topline strong {
      color: var(--ink);
    }
    .progress {
      display: grid;
      gap: 8px;
      margin: 14px 0 26px;
    }
    .progress span {
      font-weight: 800;
    }
    .phase {
      margin: 0 0 12px;
    }
    .question {
      margin: 0 0 22px;
      font-size: clamp(24px, 4.4vw, 34px);
      line-height: 1.22;
      letter-spacing: -0.035em;
    }
    .reply {
      margin: 0 0 24px;
      padding: 16px 18px;
      border-left: 4px solid var(--green);
      border-radius: 4px 14px 14px 4px;
      background: var(--green-soft);
      font-size: 17px;
    }
    .recall {
      margin: 0 0 22px;
      padding: 18px;
      border: 2px dashed var(--line-strong);
      border-radius: var(--r-md);
      color: var(--muted);
      text-align: center;
    }
    .reveal {
      width: 100%;
      min-height: 56px;
      font-size: 17px;
    }
    .learn {
      display: grid;
      gap: 14px;
      margin: 18px 0 24px;
    }
    .learn article {
      padding: 18px;
      border: 1.5px solid var(--line-strong);
      border-radius: 15px;
    }
    .learn h3 {
      display: flex;
      gap: 12px;
      line-height: 1.35;
    }
    .learn .n {
      flex: none;
      display: grid;
      place-items: center;
      width: 30px;
      height: 30px;
      border-radius: 9px;
      background: var(--yellow);
      border: 1.5px solid var(--ink);
      font-size: 14px;
    }
    .learn .reply {
      margin: 12px 0 0;
      font-size: 16px;
    }
    .tools {
      margin: 20px 0 0;
    }
    app-card-notes {
      display: block;
      margin-top: 14px;
      padding: 16px;
      border-radius: 14px;
      background: var(--sunken);
    }
    .done {
      padding: 12px 0 6px;
      text-align: center;
    }
    .done .ok {
      display: grid;
      place-items: center;
      width: 72px;
      height: 72px;
      margin: 0 auto 18px;
      border: 2.5px solid var(--ink);
      border-radius: 50%;
      background: var(--green);
      box-shadow: var(--hard);
      font-size: 30px;
    }
    .done p {
      margin: 10px 0 22px;
      color: var(--muted);
    }
    .start {
      text-align: center;
    }
    .start p {
      margin: 0 0 18px;
      color: var(--muted);
    }
  `,
  template: `
    <a class="back" [routerLink]="['/exams', id]"
      ><i class="pi pi-arrow-left" aria-hidden="true"></i> К экзамену</a
    >
    <div class="page-head">
      <h1>Занятие на сегодня</h1>
      <a class="soft" routerLink="/calendar"
        ><i class="pi pi-calendar" aria-hidden="true"></i> Календарь</a
      >
    </div>
    <section class="panel">
      @if (error()) {
        <p role="alert">{{ error() }}</p>
        <div class="actions">
          <button pButton [disabled]="busy()" (click)="load()">Обновить</button>
          <button pButton [disabled]="busy()" (click)="start()">Начать или продолжить</button>
        </div>
      } @else if (session(); as s) {
        <div class="topline">
          <span>{{ s.day | date: 'dd.MM.yyyy' }}</span>
          <span>
            Новых — <strong>{{ s.newCards }}</strong> · На повторение —
            <strong>{{ s.reviewCards }}</strong>
          </span>
        </div>
        @if (!s.done && s.totalSteps) {
          <div class="progress">
            <span>Шаг {{ s.stepNumber }} из {{ s.totalSteps }}</span>
            <div
              class="meter"
              role="progressbar"
              aria-label="Прогресс занятия"
              aria-valuemin="0"
              [attr.aria-valuemax]="s.totalSteps"
              [attr.aria-valuenow]="s.stepNumber"
            >
              <span [style.width.%]="((s.stepNumber ?? 1) / s.totalSteps) * 100"></span>
            </div>
          </div>
        }
        @if (s.done) {
          <div class="done">
            <div class="ok"><i class="pi pi-check" aria-hidden="true"></i></div>
            <h2>Занятие завершено</h2>
            <p>На сегодня всё. Результаты уже в статистике.</p>
            <a pButton class="primary" [routerLink]="['/exams', id, 'stats']"
              >Посмотреть результаты</a
            >
          </div>
        } @else if (s.phase === 'LEARN') {
          <span class="badge blue phase">Новые вопросы</span>
          <div class="learn">
            @for (card of s.learningCards; track card.id; let i = $index) {
              <article>
                <h3>
                  <span class="n">{{ i + 1 }}</span> <span>{{ card.question }}</span>
                </h3>
                <p class="text reply">{{ card.answer }}</p>
                <ng-container
                  *ngTemplateOutlet="tools; context: { $implicit: card.id, progress: true }"
                />
              </article>
            }
          </div>
          <button pButton class="primary reveal" [disabled]="busy()" (click)="advance()">
            Перейти к самопроверке <i class="pi pi-arrow-right" aria-hidden="true"></i>
          </button>
        } @else if (s.card; as card) {
          <span class="badge phase" [class.blue]="s.phase !== 'REVIEW'">{{
            s.phase === 'REVIEW' ? 'Повторение' : 'Самопроверка'
          }}</span>
          <h2 class="question">{{ card.question }}</h2>
          @if (revealed()) {
            <p class="text reply">{{ card.answer }}</p>
            <app-grade-form [busy]="busy()" (graded)="advance($event)" />
          } @else {
            <p class="recall">Вспомните ответ и сравните его с билетом.</p>
            <button pButton class="primary reveal" (click)="revealed.set(true)">
              Показать ответ
            </button>
          }
          <ng-container
            *ngTemplateOutlet="tools; context: { $implicit: card.id, progress: revealed() }"
          />
        }
      } @else if (busy()) {
        <p>Загрузка занятия…</p>
      } @else {
        <div class="start">
          <p>В занятие войдут билеты из плана на сегодня.</p>
          <button pButton class="primary" (click)="start()">Начать занятие</button>
        </div>
      }
    </section>

    <ng-template #tools let-cardId let-progress="progress">
      <div class="actions tools">
        <button
          class="soft"
          type="button"
          [attr.aria-expanded]="notesId() === cardId"
          (click)="notesId.set(notesId() === cardId ? null : cardId)"
        >
          <i class="pi pi-book" aria-hidden="true"></i>
          {{ notesId() === cardId ? 'Скрыть заметки' : 'Заметки' }}
        </button>
        @if (progress) {
          <a class="soft" [routerLink]="['/exams', id, 'cards', cardId]"
            ><i class="pi pi-chart-bar" aria-hidden="true"></i> Прогресс</a
          >
        }
      </div>
      @if (notesId() === cardId) {
        <app-card-notes [examId]="id" [cardId]="cardId" />
      }
    </ng-template>
  `,
})
export class SessionPage extends RequestState {
  private readonly study = inject(StudyService);
  protected readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
  protected readonly session = signal<Session | null>(null);
  protected readonly notesId = signal<number | null>(null);
  protected readonly revealed = signal(false);

  constructor() {
    super();
    this.watchStudyTime(() => this.load());
  }

  private readonly show = (session: Session | null) => {
    this.notesId.set(null);
    this.revealed.set(false);
    if (this.session()?.phase === 'LEARN') window.scrollTo(0, 0);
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
      409: 'Занятие недоступно или билеты изменились. Попробуйте продолжить занятие.',
    });
  }

  protected start() {
    this.run(this.study.start(this.id), this.show, {
      404: 'На сегодня нет запланированных билетов по этому экзамену.',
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
