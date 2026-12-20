import { DatePipe } from '@angular/common';
import { Component, viewChild, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { Textarea } from 'primeng/textarea';
import { forkJoin, map, switchMap } from 'rxjs';
import { GradeForm } from '../component/grade-form';
import { Confirmation, Modal } from '../component/modal';
import { RequestState } from '../component/request-state';
import { AuthService } from '../service/auth.service';
import { Card, Exam, ExamService, Note } from '../service/exam.service';
import { Answer, Progress, StudyService } from '../service/study.service';

@Component({
  imports: [
    Confirmation,
    Modal,
    DatePipe,
    FormsModule,
    RouterLink,
    ButtonDirective,
    Textarea,
    GradeForm,
  ],
  template: `
    <app-confirmation />
    <a class="back" [routerLink]="['/exams', id]">← К экзамену</a>
    @if (error() && !writing()) {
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
          <div class="toolbar">
            <h2>Мои заметки</h2>
            <button
              pButton
              class="primary"
              [disabled]="busy()"
              (click)="error.set(''); writing.set(true)"
            >
              <i class="pi pi-plus"></i> Заметка
            </button>
          </div>
          @for (note of d.notes; track note.id) {
            <p class="text">{{ note.text }}</p>
            @if (note.status === 'LOCAL') {
              <div class="actions">
                @if (d.exam.stage !== 'FINISHED') {
                  <button pButton [disabled]="busy()" (click)="propose(note.id)">
                    Предложить как дополнение
                  </button>
                }
                <button pButton [disabled]="busy()" (click)="remove(note.id)">Удалить</button>
              </div>
            } @else {
              <span class="badge">{{
                note.status === 'PROPOSED' ? 'На рассмотрении' : 'Принято'
              }}</span>
            }
          }
          @if (writing()) {
            <app-modal
              heading="Новая заметка"
              [busy]="busy()"
              [error]="error()"
              (closed)="writing.set(false); error.set('')"
            >
              <form (ngSubmit)="add()" ngNativeValidate>
                <label
                  >Текст заметки
                  <textarea
                    autofocus
                    pTextarea
                    rows="3"
                    name="text"
                    [(ngModel)]="text"
                    required
                    [readOnly]="busy()"
                  ></textarea>
                </label>
                <div>
                  <button pButton class="primary" [disabled]="busy() || !text.trim()" type="submit">
                    Добавить заметку
                  </button>
                </div>
              </form>
            </app-modal>
          }
        </section>

        @if (d.exam.stage !== 'FILLING') {
          <section class="panel">
            <h2>Мой прогресс</h2>
            <p>
              Коэффициент изучения — {{ d.progress.coef }} · Следующее повторение —
              {{ (d.progress.nextReview | date: 'dd.MM.yyyy') || 'не назначено' }}
            </p>
            @if (d.exam.stage === 'STUDYING' && !d.exam.examToday && d.card.answer) {
              <app-grade-form [busy]="busy()" (graded)="grade($event)" />
            }
            <h3>История ответов</h3>
            @for (answer of d.answers; track answer.id) {
              <p>{{ auth.formatDate(answer.answeredAt) }} · Оценка {{ answer.grade }}</p>
            } @empty {
              <p>Пока нет оценок.</p>
            }
          </section>
        }
      </div>
    } @else if (busy()) {
      <p>Загрузка карточки…</p>
    }
  `,
})
export class CardPage extends RequestState {
  private readonly confirmation = viewChild.required(Confirmation);
  private readonly api = inject(ExamService);
  private readonly study = inject(StudyService);
  private readonly params = inject(ActivatedRoute).snapshot.paramMap;
  protected readonly id = Number(this.params.get('id'));
  private readonly cardId = Number(this.params.get('cardId'));
  protected readonly data = signal<{
    exam: Exam;
    card: Card;
    notes: Note[];
    answers: Answer[];
    progress: Progress;
  } | null>(null);
  protected readonly writing = signal(false);
  protected text = '';
  protected readonly auth = inject(AuthService);

  constructor() {
    super();

    this.run(
      forkJoin({
        exam: this.api.get(this.id),
        card: this.api.card(this.id, this.cardId),
        notes: this.api.notes(this.id, this.cardId),
        answers: this.study.answers(this.id, this.cardId),
        progress: this.study.progress(this.id, this.cardId),
      }),
      (data) => this.data.set(data),
    );
  }

  protected add() {
    const text = this.text.trim();
    if (!text) return;
    this.run(this.api.addNote(this.id, this.cardId, text), (note) => {
      this.writing.set(false);
      this.text = '';
      this.data.update((d) => d && { ...d, notes: [note, ...d.notes] });
    });
  }

  protected async remove(noteId: number) {
    if (!(await this.confirmation().ask('Удалить заметку?', 'Удалить'))) return;
    this.run(this.api.deleteNote(this.id, this.cardId, noteId), () => {
      this.data.update((d) => d && { ...d, notes: d.notes.filter((note) => note.id !== noteId) });
    });
  }

  protected propose(noteId: number) {
    this.run(this.api.propose(this.id, this.cardId, { noteId }), () => {
      this.data.update(
        (d) =>
          d && {
            ...d,
            notes: d.notes.map((note) =>
              note.id === noteId ? { ...note, status: 'PROPOSED' as const } : note,
            ),
          },
      );
      this.notice.set('Заметка отправлена на рассмотрение.');
    });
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
