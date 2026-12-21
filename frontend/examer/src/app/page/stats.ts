import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { RequestState } from '../component/request-state';
import { stages } from '../service/exam.service';
import { CardStats, ExamStats, StudyService } from '../service/study.service';

@Component({
  imports: [DatePipe, DecimalPipe, RouterLink],
  styles: `
    .exams {
      display: grid;
      margin: 0;
      padding: 0;
      list-style: none;
    }
    .exam-stat {
      position: relative;
      display: grid;
      grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr) auto;
      align-items: center;
      gap: 12px 28px;
      padding: 18px 8px;
      border-top: 1px solid var(--line);
    }
    .exam-stat:first-child {
      border-top: 0;
    }
    .exam-stat:hover {
      background: var(--sunken);
    }
    .title {
      display: flex;
      align-items: center;
      gap: 10px;
      font-size: 18px;
      font-weight: 800;
      letter-spacing: -0.02em;
      color: inherit;
    }
    .title::before {
      content: '';
      position: absolute;
      inset: 0;
    }
    .title::after {
      content: '\\e901';
      font: 12px primeicons;
      color: var(--muted);
    }
    .sub {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 8px 12px;
      margin-top: 6px;
      color: var(--muted);
      font-size: 14px;
      font-weight: 600;
    }
    .ready {
      display: grid;
      gap: 6px;
    }
    .ready strong {
      font-size: 22px;
      font-weight: 800;
      letter-spacing: -0.03em;
    }
    .ready small {
      margin-left: 6px;
      font-size: 14px;
    }
    .nums {
      display: flex;
      gap: 6px;
      margin: 0;
    }
    .nums div {
      min-width: 78px;
      padding: 8px 10px;
      border-radius: 10px;
      background: var(--sunken);
    }
    .nums dt {
      color: var(--muted);
      font-size: 12.5px;
      font-weight: 650;
    }
    .nums dd {
      margin: 0;
      font-size: 17px;
      font-weight: 800;
    }
    .grade {
      font-variant-numeric: tabular-nums;
      font-weight: 800;
    }
    .empty-cell {
      color: var(--muted);
      text-align: center;
    }
    @media (max-width: 860px) {
      .exam-stat {
        grid-template-columns: minmax(0, 1fr);
        gap: 12px;
        padding-inline: 2px;
      }
      .nums div {
        flex: 1;
        min-width: 0;
      }
    }
  `,
  template: `
    <div class="page-head">
      <div>
        <h1>{{ id ? 'Статистика экзамена' : 'Моя статистика' }}</h1>
        @if (!id) {
          <p class="lede">Готовность по каждому экзамену и общий прогресс подготовки.</p>
        }
      </div>
      @if (id) {
        <a class="soft" [routerLink]="['/exams', id]"
          ><i class="pi pi-arrow-left" aria-hidden="true"></i> К экзамену</a
        >
      }
    </div>
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    } @else if (busy()) {
      <p role="status">Загрузка статистики…</p>
    } @else if (data(); as stats) {
      <div class="stack">
        @if (stats.exams.length) {
          <div class="tiles">
            @for (tile of summary(); track tile.label) {
              <div class="tile" [class.hot]="tile.hot">
                <small>{{ tile.label }}</small>
                <strong>{{ tile.value }}</strong>
              </div>
            }
          </div>
        }
        <section class="panel">
          @if (stats.exams.length) {
            <ul class="exams">
              @for (exam of stats.exams; track exam.examId) {
                <li class="exam-stat">
                  <div>
                    <a
                      class="title"
                      [routerLink]="id ? ['/exams', id] : ['/exams', exam.examId, 'stats']"
                      >{{ exam.title }}</a
                    >
                    <div class="sub">
                      <span
                        class="badge"
                        [class.green]="exam.stage === 'STUDYING'"
                        [class.gray]="exam.stage === 'FINISHED'"
                        >{{ stages[exam.stage] }}</span
                      >
                      <span>{{ exam.examDate | date: 'dd.MM.yyyy' }}</span>
                      @if (exam.atRisk && exam.stage === 'STUDYING') {
                        <span class="badge red">
                          <i class="pi pi-exclamation-triangle" aria-hidden="true"></i> Есть риск не
                          успеть
                        </span>
                      }
                    </div>
                  </div>
                  <div class="ready">
                    <div>
                      <strong>{{ exam.readinessPercent }}%</strong><small>готовность</small>
                    </div>
                    <div
                      class="meter"
                      [class.low]="exam.readinessPercent < 40"
                      [class.warn]="exam.readinessPercent >= 40 && exam.readinessPercent < 70"
                      role="progressbar"
                      aria-label="Готовность"
                      aria-valuemin="0"
                      aria-valuemax="100"
                      [attr.aria-valuenow]="exam.readinessPercent"
                    >
                      <span [style.width.%]="exam.readinessPercent"></span>
                    </div>
                  </div>
                  <dl class="nums">
                    <div>
                      <dt>Прогресс</dt>
                      <dd>{{ exam.progressPercent }}%</dd>
                    </div>
                    <div>
                      <dt>Билеты</dt>
                      <dd>{{ exam.totalCards }}</dd>
                    </div>
                    <div>
                      <dt>Знакомые</dt>
                      <dd>{{ exam.familiarCards }}</dd>
                    </div>
                    <div>
                      <dt>Новые</dt>
                      <dd>{{ exam.newCards }}</dd>
                    </div>
                  </dl>
                </li>
              }
            </ul>
          } @else {
            <div class="empty">
              <h2>Пока нечего показывать</h2>
              <p>Статистика появится после начала изучения.</p>
            </div>
          }
        </section>
        @if (id) {
          <section class="panel">
            <div class="toolbar">
              <h2>Билеты</h2>
              <a class="soft" routerLink="/stats">Все экзамены</a>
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
                      <td class="grade">{{ (card.averageGrade | number: '1.0-2') ?? '—' }}</td>
                      <td>{{ card.coef }}</td>
                      <td>{{ (card.nextReview | date: 'dd.MM.yyyy') || '—' }}</td>
                    </tr>
                  } @empty {
                    <tr>
                      <td colspan="5" class="empty-cell">Нет билетов с ответами.</td>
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
  protected readonly summary = computed(() => {
    const exams = this.data()?.exams ?? [];
    if (!exams.length) return [];
    if (this.id) {
      const [exam] = exams;
      return [
        { label: 'Готовность', value: exam.readinessPercent + '%', hot: false },
        { label: 'Прогресс', value: exam.progressPercent + '%', hot: false },
        { label: 'Билетов', value: String(exam.totalCards), hot: false },
        {
          label: 'Знакомых',
          value: exam.familiarCards + ' из ' + exam.totalCards,
          hot: false,
        },
      ];
    }
    const risky = exams.filter((exam) => exam.atRisk && exam.stage === 'STUDYING').length;
    const average = Math.round(
      exams.reduce((sum, exam) => sum + exam.readinessPercent, 0) / exams.length,
    );
    return [
      { label: 'Экзаменов', value: String(exams.length), hot: false },
      { label: 'Средняя готовность', value: average + '%', hot: false },
      { label: 'Под риском', value: String(risky), hot: risky > 0 },
    ];
  });

  constructor() {
    super();
    const study = inject(StudyService);
    this.watchStudyTime(() =>
      this.run(
        forkJoin({
          exams: study.stats(this.id),
          cards: this.id ? study.cardStats(this.id) : of([]),
        }),
        (result) => this.data.set(result),
      ),
    );
  }
}
