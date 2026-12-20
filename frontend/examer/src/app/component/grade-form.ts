import { Component, input, output } from '@angular/core';
import { ButtonDirective } from 'primeng/button';

@Component({
  selector: 'app-grade-form',
  imports: [ButtonDirective],
  template: `
    <div class="actions" role="group" aria-label="Оценка ответа">
      <button pButton type="button" class="poor" [disabled]="busy()" (click)="graded.emit(0)">
        Плохо
      </button>
      <button pButton type="button" [disabled]="busy()" (click)="graded.emit(0.5)">
        Нормально
      </button>
      <button pButton type="button" class="primary" [disabled]="busy()" (click)="graded.emit(1)">
        Отлично
      </button>
    </div>
  `,
  styles: `
    .actions .poor {
      background: #ffe2dc;
    }
    @media (max-width: 440px) {
      .actions button {
        flex: 1;
        padding-inline: 5px;
        font-size: 13px;
      }
    }
  `,
})
export class GradeForm {
  readonly busy = input.required<boolean>();
  readonly graded = output<number>();
}
