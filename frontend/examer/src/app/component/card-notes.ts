import { Component, inject, input, output, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Textarea } from 'primeng/textarea';
import { AuthService } from '../service/auth.service';
import { ChangeRequest, ExamService, Note } from '../service/exam.service';
import { Confirmation, Modal } from './modal';
import { RequestState } from './request-state';

@Component({
  selector: 'app-card-notes',
  imports: [Confirmation, Modal, FormsModule, Textarea],
  template: `
    <app-confirmation />
    <div class="toolbar">
      <h3>
        Мои заметки
        @if (notes().length) {
          <small>{{ notes().length }}</small>
        }
      </h3>
      <button
        class="soft"
        type="button"
        [disabled]="busy()"
        (click)="error.set(''); writing.set(true)"
      >
        <i class="pi pi-plus"></i> Заметка
      </button>
    </div>
    @if (error() && !writing()) {
      <p role="alert">{{ error() }}</p>
    }
    @if (notice()) {
      <p role="status">{{ notice() }}</p>
    }
    <ul>
      @for (note of notes(); track note.id) {
        <li>
          <header>
            <time [attr.datetime]="note.createdAt">{{ auth.formatDate(note.createdAt) }}</time>
            @if (note.status !== 'LOCAL') {
              <span [class.accepted]="note.status === 'ACCEPTED'">{{
                note.status === 'PROPOSED' ? 'На рассмотрении' : 'Принято'
              }}</span>
            }
          </header>
          <p class="text">{{ note.text }}</p>
          @if (note.status === 'LOCAL') {
            <div class="actions">
              @if (canPropose()) {
                <button class="soft" [disabled]="busy()" (click)="propose(note.id)">
                  <i class="pi pi-send"></i> Предложить как дополнение
                </button>
              }
              <button
                class="soft danger"
                [disabled]="busy()"
                title="Удалить заметку"
                aria-label="Удалить заметку"
                (click)="remove(note.id)"
              >
                <i class="pi pi-trash"></i>
              </button>
            </div>
          }
        </li>
      } @empty {
        @if (!error()) {
          <li class="placeholder">{{ busy() ? 'Загрузка заметок…' : 'Заметок пока нет' }}</li>
        }
      }
    </ul>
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
              rows="4"
              name="text"
              [(ngModel)]="text"
              required
              [readOnly]="busy()"
            ></textarea>
          </label>
          <button class="soft primary" [disabled]="busy() || !text.trim()" type="submit">
            Добавить заметку
          </button>
        </form>
      </app-modal>
    }
  `,
  styles: `
    :host {
      display: block;
      min-width: 0;
    }
    h3 {
      margin: 0;
      font-size: 20px;
      font-weight: 800;
    }
    .toolbar {
      margin-bottom: 14px;
      gap: 8px;
    }
    ul {
      list-style: none;
      display: grid;
      gap: 12px;
      margin: 0;
      padding: 0;
    }
    li {
      padding: 16px 18px;
      border: 1.5px solid #ecd9a0;
      border-left: 4px solid var(--yellow);
      border-radius: 4px 12px 12px 4px;
      background: #fffbea;
    }
    header {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      color: var(--muted);
      font-size: 13px;
      font-weight: 650;
    }
    header span {
      border-radius: 99px;
      background: var(--yellow);
      color: var(--ink);
      padding: 2px 10px;
      font-weight: 800;
    }
    header .accepted {
      background: var(--green-soft);
      color: var(--green-ink);
    }
    p.text {
      margin: 8px 0 0;
    }
    .actions {
      margin-top: 12px;
      gap: 6px;
    }
    .actions button {
      padding: 5px 9px;
      min-height: 34px;
      font-size: 13px;
    }
    .actions button:first-child:not(.danger) {
      flex: 0 1 auto;
      max-width: calc(100% - 46px);
    }
    .danger {
      margin-left: auto;
    }
    .placeholder {
      border: 1.5px dashed var(--line-strong);
      border-left-width: 1.5px;
      border-radius: 12px;
      color: var(--muted);
      text-align: center;
      background: #fafbfd;
    }
  `,
})
export class CardNotes extends RequestState {
  readonly examId = input.required<number>();
  readonly cardId = input.required<number>();
  readonly canPropose = input(true);
  readonly proposed = output<ChangeRequest>();
  private readonly confirmation = viewChild.required(Confirmation);
  private readonly api = inject(ExamService);
  protected readonly auth = inject(AuthService);
  protected readonly notes = signal<Note[]>([]);
  protected readonly writing = signal(false);
  protected text = '';

  ngOnInit() {
    this.run(this.api.notes(this.examId(), this.cardId()), (notes) => this.notes.set(notes));
  }

  protected add() {
    const text = this.text.trim();
    if (!text) return;
    this.run(this.api.addNote(this.examId(), this.cardId(), text), (note) => {
      this.writing.set(false);
      this.text = '';
      this.notes.update((notes) => [note, ...notes]);
    });
  }

  protected async remove(noteId: number) {
    if (!(await this.confirmation().ask('Удалить заметку?', 'Удалить'))) return;
    this.run(this.api.deleteNote(this.examId(), this.cardId(), noteId), () => {
      this.notes.update((notes) => notes.filter((note) => note.id !== noteId));
    });
  }

  protected propose(noteId: number) {
    this.run(this.api.propose(this.examId(), this.cardId(), { noteId }), (request) => {
      this.proposed.emit(request);
      this.notes.update((notes) =>
        notes.map((note) => (note.id === noteId ? { ...note, status: 'PROPOSED' } : note)),
      );
      this.notice.set('Заметка отправлена на рассмотрение.');
    });
  }
}
