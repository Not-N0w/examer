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
    article {
      padding: 20px 0;
      border-top: 1px solid #d5d8de;
      margin-top: 14px;
    }
    .tools {
      margin: 16px 0 0;
    }
    app-card-notes {
      margin-top: 14px;
      padding: 16px;
      border-radius: 14px;
      background: #f5f6f9;
    }
    h3 {
      margin: 0;
    }
  `,
  template: `
    <a class="back" [routerLink]="['/exams', id]">← К экзамену</a>
    <div class="toolbar">
      <h1>Занятие на сегодня</h1>
      <a class="soft" routerLink="/calendar"><i class="pi pi-calendar"></i> Календарь</a>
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
          <p>
            <a pButton class="primary" [routerLink]="['/exams', id, 'stats']"
              >Посмотреть результаты</a
            >
          </p>
        } @else if (s.phase === 'LEARN') {
          <h2>Новые вопросы</h2>
          @for (card of s.learningCards; track card.id; let i = $index) {
            <article>
              <h3>{{ i + 1 }}. {{ card.question }}</h3>
              <p class="text">{{ card.answer }}</p>
              <ng-container
                *ngTemplateOutlet="tools; context: { $implicit: card.id, progress: true }"
              />
            </article>
          }
          <button pButton class="primary" [disabled]="busy()" (click)="advance()">
            Перейти к самопроверке <i class="pi pi-arrow-right"></i>
          </button>
        } @else if (s.card; as card) {
          <p>{{ s.phase === 'REVIEW' ? 'Повторение' : 'Самопроверка' }}</p>
          <h2>{{ card.question }}</h2>
          @if (revealed()) {
            <p class="text">{{ card.answer }}</p>
            <app-grade-form [busy]="busy()" (graded)="advance($event)" />
          } @else {
            <p>Вспомните ответ и сравните его с карточкой.</p>
            <button pButton class="primary" (click)="revealed.set(true)">Показать ответ</button>
          }
          <ng-container
            *ngTemplateOutlet="tools; context: { $implicit: card.id, progress: revealed() }"
          />
        }
      } @else if (busy()) {
        <p>Загрузка занятия…</p>
      } @else {
        <p>В занятие войдут карточки из плана на сегодня.</p>
        <button pButton class="primary" (click)="start()">Начать занятие</button>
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
          <i class="pi pi-book"></i> {{ notesId() === cardId ? 'Скрыть заметки' : 'Заметки' }}
        </button>
        @if (progress) {
          <a class="soft" [routerLink]="['/exams', id, 'cards', cardId]"
            ><i class="pi pi-chart-bar"></i> Прогресс</a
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
    this.load();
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
