import { formatDate } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { DatePicker } from 'primeng/datepicker';
import { RequestState } from '../component/request-state';
import { AuthService } from '../service/auth.service';
import { StudyDay, StudyService } from '../service/study.service';

@Component({
  imports: [RouterLink, FormsModule, DatePicker, ButtonDirective],
  templateUrl: './calendar.html',
  styleUrl: './calendar.css',
})
export class Calendar extends RequestState {
  private readonly study = inject(StudyService);
  protected readonly days = signal<StudyDay[]>([]);
  protected readonly weekdays = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'];
  protected readonly statuses = {
    PLANNED: 'В плане',
    DONE: 'Выполнено',
    MISSED: 'Пропущено',
    DAY_OFF: 'Выходной',
  };
  private readonly auth = inject(AuthService);
  protected readonly timezone = this.auth.timezone;
  protected today = '';
  protected month = '';
  protected monthDate: Date | null = null;
  protected selected = '';
  protected offset = 0;

  constructor() {
    super();
    this.run(this.auth.me(), () => {});
    this.watchStudyTime(() => this.updateToday());
  }

  private updateToday() {
    const date = this.auth.today();
    const followToday = this.selected === this.today;
    this.today = date;
    if (followToday) this.selected = date;
    this.load(followToday ? date.slice(0, 7) : this.month);
  }

  protected pickMonth(date: Date) {
    this.load(formatDate(date, 'yyyy-MM', 'en'));
  }

  protected load(month: string) {
    if (!/^\d{4}-(0[1-9]|1[0-2])$/.test(month) || this.busy()) return;
    this.month = month;
    this.monthDate = new Date(month + '-01T00:00:00');
    this.days.set([]);
    this.run(this.study.calendar(month), (plan) => this.show(plan));
  }

  private show(plan: StudyDay[]) {
    const month = this.month;
    const [year, number] = month.split('-').map(Number);
    const count = new Date(year, number, 0).getDate();
    this.offset = (new Date(year, number - 1, 1).getDay() + 6) % 7;
    if (!this.selected.startsWith(month)) {
      this.selected = this.today.startsWith(month) ? this.today : (plan[0]?.day ?? month + '-01');
    }
    const byDay = new Map(plan.map((item) => [item.day, item]));
    this.days.set(
      Array.from({ length: count }, (_, i) => {
        const day = month + '-' + String(i + 1).padStart(2, '0');
        return (
          byDay.get(day) ?? {
            day,
            status: 'PLANNED',
            newCards: 0,
            reviewCards: 0,
            minutes: 0,
            exams: [],
            examEvents: [],
          }
        );
      }),
    );
  }

  private readonly longFormat = new Intl.DateTimeFormat('ru-RU', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  });

  protected longDate(day: string) {
    return this.longFormat.format(new Date(day + 'T12:00:00'));
  }

  protected get selectedDay() {
    return this.days().find((day) => day.day === this.selected);
  }

  protected move(delta: number) {
    const [year, month] = this.month.split('-').map(Number);
    this.load(new Date(Date.UTC(year, month - 1 + delta, 1)).toISOString().slice(0, 7));
  }

  protected canChange(day: StudyDay) {
    return (
      !day.examEvents.length &&
      day.day >= this.today &&
      (day.status === 'DAY_OFF' || (day.status === 'PLANNED' && !day.exams.some((e) => e.started)))
    );
  }

  protected change(day: StudyDay) {
    this.run(this.study.dayOff(day.day, day.status !== 'DAY_OFF'), (plan) => this.show(plan), {
      400: 'Нельзя изменить прошедший день.',
      409: 'На эту дату назначен экзамен или занятие уже началось.',
    });
  }
}
