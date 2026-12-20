import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Textarea } from 'primeng/textarea';
import { ExamDate } from '../../component/exam-date';
import { RequestState } from '../../component/request-state';
import { Exam, ExamPreview, ExamService, stages } from '../../service/exam.service';

@Component({
  imports: [ExamDate, DatePipe, FormsModule, RouterLink, ButtonDirective, InputText, Textarea],
  templateUrl: './exam-form.html',
  styles: `
    :host {
      display: block;
      max-width: 580px;
      margin: auto;
    }
    h1 {
      margin-bottom: 24px;
    }
    .preview {
      padding: 18px;
      border: 2px dashed #cdd1d9;
      border-radius: 12px;
    }
    h2 {
      margin: 12px 0 6px;
    }
    p {
      margin: 0;
    }
  `,
})
export class ExamForm extends RequestState {
  private readonly route = inject(ActivatedRoute).snapshot;
  private readonly router = inject(Router);
  private readonly exams = inject(ExamService);
  protected readonly stages = stages;
  protected readonly creating = this.route.routeConfig?.path === 'create';
  protected readonly preview = signal<ExamPreview | null>(null);
  protected title = '';
  protected examDate = '';
  protected description = '';
  protected invite = this.route.paramMap.get('code') ?? '';

  constructor() {
    super();
    if (this.invite) this.submit();
  }

  protected submit() {
    const open = (exam: Exam) => this.router.navigate(['/exams', exam.id], { replaceUrl: true });
    if (this.creating) {
      if (!this.examDate) return this.error.set('Введите дату в формате ДД.ММ.ГГГГ.');
      const title = this.title.trim();
      if (!title) return this.error.set('Введите название экзамена.');
      this.run(
        this.exams.create({
          title,
          examDate: this.examDate,
          description: this.description.trim() || null,
        }),
        open,
      );
      return;
    }

    const code = this.invite
      .trim()
      .match(/(?:^|\/join\/)([a-f0-9]{32})\/?(?:[?#].*)?$/i)?.[1]
      .toLowerCase();
    if (!code) return this.error.set('Вставьте ссылку на экзамен или код из 32 символов.');
    const errors = {
      403: 'У вас нет доступа к этому экзамену.',
      404: 'Приглашение не найдено. Проверьте код.',
      409: 'Вы уже участвуете в этом экзамене.',
    };
    if (this.preview()) this.run(this.exams.join(code), open, errors);
    else this.run(this.exams.preview(code), (exam) => this.preview.set(exam), errors);
  }
}
