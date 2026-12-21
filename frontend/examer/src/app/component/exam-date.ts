import { formatDate } from '@angular/common';
import { Component, computed, inject, model, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePicker } from 'primeng/datepicker';
import { InputMask } from 'primeng/inputmask';
import { AuthService } from '../service/auth.service';

@Component({
  selector: 'app-exam-date',
  imports: [DatePicker, FormsModule, InputMask],
  template: `
    <label for="examDate">Дата экзамена</label>
    <div class="field">
      <p-inputmask
        inputId="examDate"
        mask="99.99.9999"
        placeholder="ДД.ММ.ГГГГ"
        [ngModel]="display"
        [ngModelOptions]="{ standalone: true }"
        (ngModelChange)="typeDate($event)"
        [required]="true"
      />
      <button
        type="button"
        aria-label="Выбрать дату"
        [attr.aria-expanded]="expanded()"
        (click)="expanded.set(!expanded())"
      >
        <i class="pi pi-calendar"></i>
      </button>
    </div>
    @if (expanded()) {
      <p-datepicker
        [inline]="true"
        [defaultDate]="today()"
        [ngModel]="date()"
        [ngModelOptions]="{ standalone: true }"
        (onSelect)="select($event)"
      >
        <ng-template #date let-day>
          <span
            [class.today]="
              day.year === today()?.getFullYear() &&
              day.month === today()?.getMonth() &&
              day.day === today()?.getDate()
            "
          >
            {{ day.day }}
          </span>
        </ng-template>
      </p-datepicker>
    }
  `,
  styles: `
    :host {
      display: block;
      min-width: 0;
    }
    .field {
      position: relative;
    }
    p-inputmask {
      display: block;
    }
    .field button {
      position: absolute;
      inset: 3px 4px 3px auto;
      width: 40px;
      border: 0;
      border-radius: 9px;
      background: transparent;
      color: var(--ink);
    }
    .field button:hover {
      background: var(--sunken);
    }
    .today {
      text-decoration: underline 2px;
      text-underline-offset: 3px;
    }
    p-datepicker {
      display: block;
      margin-top: 8px;
    }
  `,
})
export class ExamDate {
  readonly value = model.required<string>();
  private readonly auth = inject(AuthService);
  protected readonly today = computed(() => {
    const day = this.auth.today();
    return day ? new Date(day + 'T12:00:00') : null;
  });
  protected readonly expanded = signal(false);
  protected readonly date = computed(() =>
    this.value() ? new Date(this.value() + 'T00:00:00') : null,
  );
  protected display = '';

  ngOnInit() {
    this.display = this.value().split('-').reverse().join('.');
  }

  protected typeDate(value: string | null) {
    this.display = value ?? '';
    const iso = this.display.split('.').reverse().join('-');
    const date = new Date(iso + 'T00:00:00');
    this.value.set(
      /^\d{4}-\d{2}-\d{2}$/.test(iso) &&
        !isNaN(date.getTime()) &&
        formatDate(date, 'yyyy-MM-dd', 'en') === iso
        ? iso
        : '',
    );
  }

  protected select(date: Date) {
    this.display = formatDate(date, 'dd.MM.yyyy', 'en');
    this.value.set(formatDate(date, 'yyyy-MM-dd', 'en'));
    this.expanded.set(false);
  }
}
