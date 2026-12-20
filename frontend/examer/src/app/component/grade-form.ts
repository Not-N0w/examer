import { Component, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ButtonDirective } from 'primeng/button';
import { InputText } from 'primeng/inputtext';

@Component({
  selector: 'app-grade-form',
  imports: [FormsModule, ButtonDirective, InputText],
  template: `
    <form class="inline" (ngSubmit)="submit()" ngNativeValidate>
      <label
        >Оценка ответа от 0 до 1
        <input
          pInputText
          name="grade"
          type="number"
          min="0"
          max="1"
          step="0.01"
          [(ngModel)]="grade"
          required
          placeholder="0,75"
          [disabled]="busy()"
        />
      </label>
      <button pButton class="primary" type="submit" [disabled]="busy()">Сохранить оценку</button>
    </form>
  `,
})
export class GradeForm {
  readonly busy = input.required<boolean>();
  readonly graded = output<number>();
  protected grade: number | null = null;

  protected submit() {
    if (this.grade === null || this.busy()) return;
    this.graded.emit(this.grade);
    this.grade = null;
  }
}
