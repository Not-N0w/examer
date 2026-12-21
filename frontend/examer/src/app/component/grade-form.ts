import { Component, input, output } from '@angular/core';

@Component({
  selector: 'app-grade-form',
  template: `
    <p class="ask" id="grade-label">Как вы ответили?</p>
    <div class="grades" role="group" aria-labelledby="grade-label">
      <button type="button" class="poor" [disabled]="busy()" (click)="graded.emit(0)">
        <i class="pi pi-times-circle" aria-hidden="true"></i> Плохо
      </button>
      <button type="button" class="mid" [disabled]="busy()" (click)="graded.emit(0.5)">
        <i class="pi pi-minus-circle" aria-hidden="true"></i> Нормально
      </button>
      <button type="button" class="great" [disabled]="busy()" (click)="graded.emit(1)">
        <i class="pi pi-check-circle" aria-hidden="true"></i> Отлично
      </button>
    </div>
  `,
  styles: `
    .ask {
      margin: 0 0 10px;
      color: var(--muted);
      font-weight: 700;
    }
    .grades {
      display: grid;
      grid-template-columns: repeat(3, minmax(0, 1fr));
      gap: 10px;
    }
    button {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 8px;
      min-height: 58px;
      padding: 8px 10px;
      border: 2px solid var(--ink);
      border-radius: var(--r-md);
      color: var(--ink);
      font-size: 17px;
      font-weight: 800;
      box-shadow: var(--hard-sm);
      transition:
        transform 120ms,
        box-shadow 120ms,
        filter 120ms;
    }
    button:hover:not(:disabled) {
      filter: brightness(0.96);
    }
    button:active:not(:disabled) {
      transform: translate(2px, 2px);
      box-shadow: none;
    }
    .poor {
      background: var(--red-soft);
    }
    .mid {
      background: var(--yellow-soft);
    }
    .great {
      background: var(--green);
    }
    @media (max-width: 440px) {
      button {
        flex-direction: column;
        gap: 2px;
        min-height: 64px;
        padding-inline: 4px;
        font-size: 13.5px;
      }
    }
  `,
})
export class GradeForm {
  readonly busy = input.required<boolean>();
  readonly graded = output<number>();
}
