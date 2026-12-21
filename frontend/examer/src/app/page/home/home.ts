import { CdkDrag, CdkDragHandle, CdkDropList, moveItemInArray } from '@angular/cdk/drag-drop';
import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { switchMap, tap } from 'rxjs';
import { daysLabel, daysUntil } from '../../component/days';
import { RequestState } from '../../component/request-state';
import { AuthService } from '../../service/auth.service';
import { Exam, ExamService, roles, stages } from '../../service/exam.service';

@Component({
  imports: [DatePipe, RouterLink, ButtonDirective, CdkDrag, CdkDragHandle, CdkDropList],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home extends RequestState {
  private readonly api = inject(ExamService);
  private readonly auth = inject(AuthService);
  protected readonly signedIn = this.auth.signedIn;
  protected readonly exams = signal<Exam[]>([]);
  protected readonly stages = stages;
  protected readonly roles = roles;
  protected readonly upcoming = computed(
    () =>
      this.exams()
        .filter((exam) => exam.stage !== 'FINISHED' && this.daysLeft(exam.examDate) >= 0)
        .sort((a, b) => a.examDate.localeCompare(b.examDate))[0] ?? null,
  );

  constructor() {
    super();
    if (this.signedIn) this.watchStudyTime(() => this.load());
  }

  protected daysLeft(date: string) {
    return daysUntil(date, this.auth.today());
  }

  protected leftLabel(date: string) {
    return daysLabel(this.daysLeft(date));
  }

  protected load() {
    this.run(this.api.list(), (exams) => this.exams.set(exams));
  }

  protected move(from: number, to: number) {
    const original = this.exams();
    if (this.busy() || from === to || to < 0 || to >= original.length) return;
    const updated = [...original];
    moveItemInArray(updated, from, to);
    this.exams.set(updated);
    this.run(
      this.api.priorities(updated).pipe(
        tap({ error: () => this.exams.set(original) }),
        switchMap(() => this.api.list()),
      ),
      (exams) => {
        this.exams.set(exams);
        this.notice.set('Приоритеты сохранены.');
      },
    );
  }

  protected reset() {
    this.run(this.api.resetPriorities().pipe(switchMap(() => this.api.list())), (exams) => {
      this.exams.set(exams);
      this.notice.set('Приоритеты снова определяются по дате экзамена.');
    });
  }
}
