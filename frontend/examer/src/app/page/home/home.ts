import { CdkDrag, CdkDragHandle, CdkDropList, moveItemInArray } from '@angular/cdk/drag-drop';
import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { switchMap, tap } from 'rxjs';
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
  protected readonly signedIn = inject(AuthService).signedIn;
  protected readonly exams = signal<Exam[]>([]);
  protected readonly stages = stages;
  protected readonly roles = roles;

  constructor() {
    super();
    if (this.signedIn) this.load();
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
