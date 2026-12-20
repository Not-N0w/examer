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
    .history {
      list-style: none;
      padding: 0;
      margin: 0;
    }
    .history li {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 8px 14px;
      padding: 13px 0;
      border-top: 1px solid #e1e4eb;
    }
    .history time {
      font-size: 15px;
      font-weight: 650;
    }
    .history i {
      color: #70798a;
    }
    .grade {
      margin-left: auto;
      padding: 5px 12px;
      font-size: 14px;
      font-weight: 800;
      border-radius: 9px;
      color: #754c00;
      background: #fff1be;
    }
    .grade.poor {
      background: #ffe2dc;
      color: #962836;
    }
    .grade.great {
      background: #d7f8e1;
      color: #155131;
    }
    .metrics {
      display: flex;
      flex-wrap: wrap;
      gap: 16px 40px;
      margin: 18px 0;
    }
    .metrics strong {
      display: block;
      font-size: 20px;
    }
    h3 {
      margin: 26px 0 12px;
    }
  `,
  template: `
    <a class="back" [routerLink]="['/exams', id]">← К экзамену</a>
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    }
    @if (notice()) {
      <p role="status">{{ notice() }}</p>
    }
    @if (data(); as d) {
      <div class="stack">
        <section class="panel">
          <h1>{{ d.card.question }}</h1>
          <p class="text">{{ d.card.answer || 'Ответ пока не добавлен.' }}</p>
          <small>{{ d.card.minutesToLearn }} мин на изучение</small>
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
            <div class="metrics">
              <div>
                <small>Коэффициент изучения</small><strong>{{ d.progress.coef }}</strong>
              </div>
              <div>
                <small>Следующее повторение</small
                ><strong>{{
                  (d.progress.nextReview | date: 'dd.MM.yyyy') || 'Не назначено'
                }}</strong>
              </div>
            </div>
            @if (d.exam.stage === 'STUDYING' && !d.exam.examToday && d.card.answer) {
              <app-grade-form [busy]="busy()" (graded)="grade($event)" />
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
      <p>Загрузка карточки…</p>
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

    this.run(
      forkJoin({
        exam: this.api.get(this.id),
        card: this.api.card(this.id, this.cardId),
        answers: this.study.answers(this.id, this.cardId),
        progress: this.study.progress(this.id, this.cardId),
      }),
      (data) => this.data.set(data),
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
