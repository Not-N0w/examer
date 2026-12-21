import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CardNotes } from '../component/card-notes';
import { forkJoin, map, switchMap } from 'rxjs';
import { GradeForm } from '../component/grade-form';
import { RequestState } from '../component/request-state';
import { AuthService } from '../service/auth.service';
import { Card, Exam, ExamService } from '../service/exam.service';
import { Answer, Progress, StudyService } from '../service/study.service';

@Component({
  imports: [DatePipe, RouterLink, GradeForm, CardNotes],
  styles: `
    :host {
      display: block;
      max-width: 820px;
      margin-inline: auto;
    }
    h1 {
      font-size: clamp(26px, 4vw, 36px);
      line-height: 1.2;
    }
    .reply {
      margin: 18px 0 14px;
      padding: 16px 18px;
      border-left: 4px solid var(--green);
      border-radius: 4px 14px 14px 4px;
      background: var(--green-soft);
    }
    .reply.none {
      border-left-color: var(--line-strong);
      background: var(--sunken);
      color: var(--muted);
    }
    .facts {
      display: inline-flex;
      align-items: center;
      gap: 8px;
    }
    .metrics {
      margin: 18px 0 22px;
    }
    .metrics .tile strong {
      font-size: clamp(20px, 3vw, 26px);
    }
    .history {
      position: relative;
      margin: 0;
      padding: 0;
      list-style: none;
    }
    .history li {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 8px 14px;
      padding: 13px 0;
      border-top: 1px solid var(--line);
    }
    .history time {
      font-size: 15px;
      font-weight: 650;
    }
    .history i {
      color: var(--muted);
    }
    .grade {
      margin-left: auto;
      padding: 4px 12px;
      font-size: 14px;
      font-weight: 800;
      border: 1.5px solid #e0b64a;
      border-radius: 99px;
      color: var(--yellow-ink);
      background: var(--yellow-soft);
    }
    .grade.poor {
      background: var(--red-soft);
      border-color: #e79aa6;
      color: var(--red-ink);
    }
    .grade.great {
      background: var(--green-soft);
      border-color: #7fcf9f;
      color: var(--green-ink);
    }
    h3 {
      display: flex;
      align-items: center;
      gap: 10px;
      margin: 28px 0 8px;
    }
    h3 small {
      padding: 1px 8px;
      border-radius: 99px;
      background: var(--sunken);
      color: var(--ink);
      font-size: 13px;
      font-weight: 800;
    }
    .grading {
      margin-top: 4px;
    }
  `,
  template: `
    <a class="back" [routerLink]="['/exams', id]"
      ><i class="pi pi-arrow-left" aria-hidden="true"></i> К экзамену</a
    >
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    }
    @if (notice()) {
      <p class="notice" role="status">
        <i class="pi pi-check-circle" aria-hidden="true"></i> {{ notice() }}
      </p>
    }
    @if (data(); as d) {
      <div class="stack">
        <section class="panel">
          <h1>{{ d.card.question }}</h1>
          <p class="text reply" [class.none]="!d.card.answer">
            {{ d.card.answer || 'Ответ пока не добавлен.' }}
          </p>
          <small class="facts"
            ><i class="pi pi-clock" aria-hidden="true"></i> {{ d.card.minutesToLearn }} мин на
            изучение</small
          >
        </section>

        <section class="panel">
          <app-card-notes
            [examId]="id"
            [cardId]="d.card.id"
            [canPropose]="d.exam.stage !== 'FINISHED'"
          />
        </section>

        @if (d.exam.stage !== 'FILLING') {
          <section class="panel">
            <h2>Мой прогресс</h2>
            <div class="tiles metrics">
              <div class="tile">
                <small>Коэффициент изучения</small><strong>{{ d.progress.coef }}</strong>
              </div>
              <div class="tile">
                <small>Следующее повторение</small
                ><strong>{{
                  (d.progress.nextReview | date: 'dd.MM.yyyy') || 'Не назначено'
                }}</strong>
              </div>
            </div>
            @if (d.exam.stage === 'STUDYING' && !d.exam.examToday && d.card.answer) {
              <div class="grading">
                <app-grade-form [busy]="busy()" (graded)="grade($event)" />
              </div>
            }
            <h3>
              История ответов <small>{{ d.answers.length }}</small>
            </h3>
            <ol class="history">
              @for (answer of d.answers; track answer.id) {
                <li>
                  <i class="pi pi-clock" aria-hidden="true"></i>
                  <time [attr.datetime]="answer.answeredAt">{{
                    auth.formatDate(answer.answeredAt)
                  }}</time>
                  <span
                    class="grade"
                    [class.poor]="answer.grade < 0.5"
                    [class.great]="answer.grade >= 0.9"
                  >
                    @switch (answer.grade) {
                      @case (0) {
                        Плохо
                      }
                      @case (0.5) {
                        Нормально
                      }
                      @case (1) {
                        Отлично
                      }
                      @default {
                        Оценка {{ answer.grade }}
                      }
                    }
                  </span>
                </li>
              } @empty {
                <li><small>Пока нет оценок</small></li>
              }
            </ol>
          </section>
        }
      </div>
    } @else if (busy()) {
      <p>Загрузка билета…</p>
    }
  `,
})
export class CardPage extends RequestState {
  private readonly api = inject(ExamService);
  private readonly study = inject(StudyService);
  private readonly params = inject(ActivatedRoute).snapshot.paramMap;
  protected readonly id = Number(this.params.get('id'));
  private readonly cardId = Number(this.params.get('cardId'));
  protected readonly data = signal<{
    exam: Exam;
    card: Card;
    answers: Answer[];
    progress: Progress;
  } | null>(null);
  protected readonly auth = inject(AuthService);

  constructor() {
    super();

    this.watchStudyTime(() =>
      this.run(
        forkJoin({
          exam: this.api.get(this.id),
          card: this.api.card(this.id, this.cardId),
          answers: this.study.answers(this.id, this.cardId),
          progress: this.study.progress(this.id, this.cardId),
        }),
        (data) => this.data.set(data),
      ),
    );
  }

  protected grade(grade: number) {
    const request = this.study
      .grade(this.id, this.cardId, grade)
      .pipe(
        switchMap((answer) =>
          this.study.progress(this.id, this.cardId).pipe(map((progress) => ({ answer, progress }))),
        ),
      );
    this.run(request, ({ answer, progress }) => {
      this.data.update((d) => d && { ...d, progress, answers: [answer, ...d.answers] });
      this.notice.set('Оценка сохранена.');
    });
  }
}
