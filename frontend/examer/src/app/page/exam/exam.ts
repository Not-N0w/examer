import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthService } from '../../service/auth.service';
import { CardNotes } from '../../component/card-notes';
import { Avatar } from '../../component/avatar';
import { daysLabel, daysUntil } from '../../component/days';
import { Confirmation, Modal } from '../../component/modal';
import { ExamDate } from '../../component/exam-date';
import { RequestState } from '../../component/request-state';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Popover } from 'primeng/popover';
import { Textarea } from 'primeng/textarea';
import { forkJoin, interval, of, switchMap } from 'rxjs';
import {
  Card,
  ChangeRequest,
  Exam,
  ExamService,
  Member,
  roles,
  stages,
} from '../../service/exam.service';

type Tab = 'cards' | 'members' | 'requests';
type Action = 'exam' | 'invite' | 'card' | 'answer' | 'request' | 'format';

@Component({
  imports: [
    ExamDate,
    Confirmation,
    Modal,
    DatePipe,
    FormsModule,
    RouterLink,
    ButtonDirective,
    InputText,
    Textarea,
    Popover,
    Avatar,
    CardNotes,
  ],
  templateUrl: './exam.html',
  styleUrl: './exam.css',
})
export class ExamPage extends RequestState {
  private readonly confirmation = viewChild.required(Confirmation);
  private readonly api = inject(ExamService);
  protected readonly auth = inject(AuthService);
  private readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
  private readonly router = inject(Router);
  protected readonly stages = stages;
  protected readonly roles = roles;
  protected readonly exam = signal<Exam | null>(null);
  protected readonly expanded = signal(new Set<number>());
  protected readonly cards = signal<Card[]>([]);
  protected readonly members = signal<Member[]>([]);
  protected readonly requests = signal<ChangeRequest[]>([]);
  protected readonly search = signal('');
  protected readonly results = computed(() => {
    const term = this.search().trim().toLowerCase();
    if (!term) return this.cards();
    return this.cards().filter(
      (card) =>
        card.question.toLowerCase().includes(term) || card.answer?.toLowerCase().includes(term),
    );
  });
  protected readonly answered = computed(() => this.cards().filter((card) => !!card.answer).length);
  protected readonly needed = 10;
  protected readonly gate = computed(() =>
    Math.min(100, Math.round((this.answered() / this.needed) * 100)),
  );
  protected readonly cardsById = computed(
    () => new Map(this.cards().map((card) => [card.id, card])),
  );
  protected readonly authors = computed(
    () => new Map(this.members().map((member) => [member.userId, member.login])),
  );
  protected minutes = 10;
  protected readonly copied = signal('');
  protected tab: Tab = 'cards';
  protected action: Action | null = null;
  protected get heading() {
    switch (this.action) {
      case 'exam':
        return 'Изменить экзамен';
      case 'format':
        return 'Формат файла с вопросами';
      case 'invite':
        return 'Пригласить участников';
      case 'card':
        return this.selected ? 'Изменить карточку' : 'Новая карточка';
      case 'answer':
        return 'Добавить ответ';
      default:
        return 'Новый запрос';
    }
  }
  protected selected?: Card;
  protected title = '';
  protected examDate = '';
  protected question = '';
  protected answer = '';
  protected readonly invitation = computed(() => {
    const code = this.exam()?.inviteCode;
    return code ? [new URL('join/' + code, document.baseURI).href, code] : [];
  });

  constructor() {
    super();
    this.load();
    let day = this.localDay();
    interval(60000)
      .pipe(takeUntilDestroyed())
      .subscribe(() => {
        const exam = this.exam();
        if (!exam || exam.stage === 'FINISHED' || this.busy() || this.action) return;
        const today = this.localDay();
        if (today !== day || Date.now() >= Date.parse(exam.deadline)) {
          this.run(this.api.get(this.id), (updated) => {
            this.exam.set(updated);
            day = today;
          });
        }
      });
  }

  private localDay() {
    return new Intl.DateTimeFormat('sv-SE', { timeZone: this.auth.timezone() }).format(new Date());
  }

  protected leftLabel(date: string) {
    return daysLabel(daysUntil(date, this.auth.timezone()));
  }

  protected toggleCard(id: number) {
    const open = new Set(this.expanded());
    if (open.has(id)) open.delete(id);
    else open.add(id);
    this.expanded.set(open);
  }

  protected load() {
    const data = this.api.get(this.id).pipe(
      switchMap((exam) =>
        forkJoin({
          exam: of(exam),
          cards: this.api.cards(this.id),
          members: this.api.members(this.id),
          requests: exam.role !== 'MEMBER' ? this.api.requests(this.id) : of([]),
        }),
      ),
    );

    this.run(data, ({ exam, cards, members, requests }) => {
      this.exam.set(exam);
      this.search.set('');
      this.cards.set(cards);
      this.members.set(members);
      this.requests.set(requests);
      if (this.tab === 'requests' && exam.role === 'MEMBER') {
        this.tab = 'cards';
      }
    });
  }

  protected async nextStage(exam: Exam) {
    const filling = exam.stage === 'FILLING';
    if (
      !(await this.confirmation().ask(
        (filling ? 'Начать изучение?' : 'Завершить экзамен?') +
          ' Вернуться к предыдущему этапу будет нельзя.',
      ))
    )
      return;
    this.run(this.api.nextStage(this.id), () => this.load(), {
      409: filling ? 'Нужно минимум 10 карточек с ответами.' : 'Экзамен уже завершён.',
    });
  }

  protected async manage(member: Member, action: 'moderator' | 'block') {
    const enable = action === 'moderator' ? member.role !== 'MODERATOR' : !member.blocked;
    if (
      action === 'block' &&
      enable &&
      !(await this.confirmation().ask('Заблокировать участника ' + member.login + '?'))
    )
      return;
    this.run(this.api.member(this.id, member.userId, action, enable), () => this.load());
  }

  protected editExam(item: Exam) {
    this.title = item.title;
    this.examDate = item.examDate;
    this.open('exam');
  }

  protected saveExam() {
    if (!this.examDate) return this.error.set('Введите дату в формате ДД.ММ.ГГГГ.');
    if (!this.title.trim()) return this.error.set('Введите название экзамена.');
    this.run(this.api.update(this.id, this.title.trim(), this.examDate), (exam) => {
      this.exam.set(exam);
      this.done('Экзамен изменён.');
    });
  }

  protected async deleteExam() {
    if (
      await this.confirmation().ask(
        'Удалить экзамен со всеми карточками и результатами для всех участников?',
        'Удалить',
      )
    ) {
      this.run(this.api.remove(this.id), () => this.router.navigateByUrl('/'));
    }
  }

  protected async leave() {
    let message = 'Выйти из экзамена?';
    if (this.exam()?.role === 'OWNER') {
      const active = this.members().filter((m) => !m.blocked && m.role !== 'OWNER');
      const next = active.find((m) => m.role === 'MODERATOR') ?? active[0];
      message += next
        ? ' Новым владельцем станет ' + next.login + '.'
        : ' Других активных участников нет, экзамен будет удалён.';
    }
    if (await this.confirmation().ask(message, 'Выйти')) {
      this.run(this.api.leave(this.id), () => this.router.navigateByUrl('/'));
    }
  }

  protected importQuestions(input: HTMLInputElement) {
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    this.run(
      this.api.importQuestions(this.id, file),
      (count) => {
        this.load();
        this.notice.set('Добавлено вопросов — ' + count);
      },
      {
        400: 'Выберите текстовый файл UTF-8 с вопросами по одному на строку.',
        413: 'Файл слишком большой.',
      },
    );
  }

  protected download() {
    this.run(this.api.exportCards(this.id), (blob) => {
      const link = document.createElement('a');
      link.href = URL.createObjectURL(blob);
      link.download = 'exam-' + this.id + '.txt';
      link.click();
      setTimeout(() => URL.revokeObjectURL(link.href), 1000);
    });
  }

  protected async remove(card: Card) {
    if (await this.confirmation().ask('Удалить карточку «' + card.question + '»?', 'Удалить')) {
      this.run(this.api.deleteCard(this.id, card.id), () => this.load());
    }
  }

  protected open(action: Action, card?: Card) {
    this.action = action;
    this.selected = card;
    this.question = card?.question ?? '';
    this.answer = action === 'answer' ? '' : (card?.answer ?? '');
    this.minutes = card?.minutesToLearn ?? 10;
    this.copied.set('');
    this.error.set('');
    this.notice.set('');
  }

  protected async copy(input: HTMLInputElement) {
    try {
      await navigator.clipboard.writeText(input.value);
      this.copied.set(input.value);
    } catch {
      input.select();
      this.error.set('Скопируйте выделенный текст вручную.');
    }
  }

  protected save() {
    const answer = this.answer.trim();
    const card = this.selected;
    if (this.action === 'card') {
      const question = this.question.trim();
      if (!question) return this.error.set('Введите вопрос.');
      const data = { question, answer, minutesToLearn: this.minutes };
      const save = card
        ? this.api.editCard(this.id, card.id, data)
        : this.api.addCard(this.id, data);
      this.run(save, (saved) =>
        this.saveCard(saved, card ? 'Карточка изменена.' : 'Карточка добавлена.'),
      );
      return;
    }
    if (!card) return;
    if (!answer) return this.error.set('Введите текст ответа.');
    if (this.action === 'answer') {
      this.run(this.api.editCard(this.id, card.id, { answer }), (saved) =>
        this.saveCard(saved, 'Ответ добавлен.'),
      );
      return;
    }
    if (answer === card.answer?.trim()) return this.error.set('Измените ответ перед отправкой.');
    this.run(this.api.propose(this.id, card.id, { newAnswer: answer }), (request) => {
      this.addRequest(request);
      this.done('Запрос отправлен на рассмотрение.');
    });
  }

  protected addRequest(request: ChangeRequest) {
    if (this.exam()?.role !== 'MEMBER') this.requests.update((items) => [...items, request]);
  }

  protected review(request: ChangeRequest, decision: 'apply' | 'reject') {
    this.run(
      this.api.review(this.id, request.id, decision),
      () => {
        if (decision === 'apply') this.load();
        else this.requests.update((items) => items.filter((item) => item.id !== request.id));
        this.notice.set(decision === 'apply' ? 'Ответ обновлён.' : 'Запрос отклонён.');
      },
      { 409: 'Ответ или запрос уже изменился. Обновите список перед рассмотрением.' },
    );
  }

  private saveCard(saved: Card, message: string) {
    this.cards.update((cards) =>
      this.selected
        ? cards.map((card) => (card.id === saved.id ? saved : card))
        : [...cards, saved],
    );
    this.search.set('');
    if (this.exam()?.stage === 'STUDYING') {
      this.run(this.api.get(this.id), (exam) => this.exam.set(exam));
    }
    this.done(message);
  }

  private done(message: string) {
    this.action = null;
    this.notice.set(message);
  }
}
