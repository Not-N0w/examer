import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ProgressBar } from 'primeng/progressbar';
import { forkJoin, of } from 'rxjs';
import { RequestState } from '../component/request-state';
import { stages } from '../service/exam.service';
import { CardStats, ExamStats, StudyService } from '../service/study.service';

@Component({
  imports: [DatePipe, DecimalPipe, RouterLink, ProgressBar],
  template: `
    <div class="toolbar">
      <h1>{{ id ? 'Статистика экзамена' : 'Моя статистика' }}</h1>
      @if (id) {
        <a [routerLink]="['/exams', id]">К экзамену</a>
      } @else {
        <a routerLink="/">К экзаменам</a>
      }
    </div>
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    } @else if (busy()) {
      <p role="status">Загрузка статистики…</p>
    } @else if (data(); as stats) {
      <div class="stack">
        <section class="panel">
          @if (stats.exams.length) {
            <p>
              <small
                >Риск не успеть означает, что при текущих оценках не все карточки и повторения
                помещаются в план до экзамена. Учитываются выходные и лимит 10 часов в день.</small
              >
            </p>
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Экзамен</th>
                    <th>Дата</th>
                    <th>Этап</th>
                    <th>Карточки</th>
                    <th>Знакомые</th>
                    <th>Новые</th>
                    <th>Прогресс</th>
                    <th>Готовность</th>
                  </tr>
                </thead>
                <tbody>
                  @for (exam of stats.exams; track exam.examId) {
                    <tr>
                      <td>
                        <a [routerLink]="id ? ['/exams', id] : ['/exams', exam.examId, 'stats']">{{
                          exam.title
                        }}</a>
                        @if (exam.atRisk && exam.stage === 'STUDYING') {
                          <div class="badge">Есть риск не успеть</div>
                        }
                      </td>
                      <td>{{ exam.examDate | date: 'dd.MM.yyyy' }}</td>
                      <td>{{ stages[exam.stage] }}</td>
                      <td>{{ exam.totalCards }}</td>
                      <td>{{ exam.familiarCards }}</td>
                      <td>{{ exam.newCards }}</td>
                      <td>{{ exam.progressPercent }}%</td>
                      <td>
                        <p-progressbar
                          [value]="exam.readinessPercent"
                          [showValue]="false"
                          [style]="{ height: '10px', minWidth: '100px' }"
                        />
                        {{ exam.readinessPercent }}%
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          } @else {
            <p>Статистика появится после начала изучения.</p>
          }
        </section>
        @if (id) {
          <section class="panel">
            <div class="toolbar">
              <h2>Карточки</h2>
              <a routerLink="/stats">Все экзамены</a>
            </div>
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Вопрос</th>
                    <th>Ответы</th>
                    <th>Средняя оценка</th>
                    <th>Коэффициент</th>
                    <th>Повторение</th>
                  </tr>
                </thead>
                <tbody>
                  @for (card of stats.cards; track card.cardId) {
                    <tr>
                      <td>
                        <a [routerLink]="['/exams', id, 'cards', card.cardId]">{{
                          card.question
                        }}</a>
                      </td>
                      <td>{{ card.answerCount }}</td>
                      <td>{{ (card.averageGrade | number: '1.0-2') ?? '—' }}</td>
                      <td>{{ card.coef }}</td>
                      <td>{{ (card.nextReview | date: 'dd.MM.yyyy') || '—' }}</td>
                    </tr>
                  } @empty {
                    <tr>
                      <td colspan="5">Нет карточек с ответами.</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </section>
        }
      </div>
    }
  `,
})
export class Stats extends RequestState {
  protected readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id')) || null;
  protected readonly stages = stages;
  protected readonly data = signal<{ exams: ExamStats[]; cards: CardStats[] } | null>(null);

  constructor() {
    super();
    const study = inject(StudyService);
    this.run(
      forkJoin({
        exams: study.stats(this.id),
        cards: this.id ? study.cardStats(this.id) : of([]),
      }),
      (result) => this.data.set(result),
    );
  }
}
