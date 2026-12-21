import { Component, ElementRef, input, output, signal, viewChild } from '@angular/core';
import { ButtonDirective } from 'primeng/button';

@Component({
  selector: 'app-modal',
  template: `
    <dialog
      #dialog
      class="panel"
      [attr.aria-label]="heading()"
      (cancel)="$event.preventDefault(); close()"
    >
      <header>
        <h2>{{ heading() }}</h2>
        <button type="button" aria-label="Закрыть" [disabled]="busy()" (click)="close()">
          <i class="pi pi-times"></i>
        </button>
      </header>
      <div class="body">
        <ng-content />
        @if (error()) {
          <p role="alert">{{ error() }}</p>
        }
      </div>
    </dialog>
  `,
  styles: `
    dialog {
      width: min(540px, 100% - 32px);
      max-height: 90dvh;
      padding: 0;
      overflow: auto;
      overflow-wrap: anywhere;
      overscroll-behavior: contain;
      opacity: 1;
      transform: none;
      transition:
        opacity 160ms,
        transform 160ms,
        overlay 160ms allow-discrete,
        display 160ms allow-discrete;
    }
    @starting-style {
      dialog[open] {
        opacity: 0;
        transform: translateY(10px) scale(0.98);
      }
    }
    dialog::backdrop {
      background: color-mix(in srgb, var(--ink) 55%, transparent);
      backdrop-filter: blur(2px);
    }
    header {
      position: sticky;
      top: 0;
      z-index: 1;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
      padding: 18px clamp(18px, 3vw, 26px);
      background: var(--yellow-soft);
      border-bottom: 2px solid var(--ink);
    }
    .body {
      display: block;
      padding: clamp(18px, 3vw, 26px);
    }
    h2 {
      margin: 0;
      font-size: 21px;
    }
    header button {
      display: grid;
      place-items: center;
      width: 36px;
      height: 36px;
      background: var(--surface);
      border: 1.5px solid var(--ink);
      border-radius: 10px;
      color: inherit;
    }
    header button:hover:not(:disabled) {
      background: var(--sunken);
    }
    @media (prefers-reduced-motion: reduce) {
      dialog {
        transition: none;
      }
    }
  `,
})
export class Modal {
  readonly heading = input.required<string>();
  readonly busy = input(false);
  readonly error = input('');
  readonly closed = output();
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  ngAfterViewInit() {
    this.dialog().nativeElement.showModal();
  }

  close() {
    if (this.busy()) return;
    this.dialog().nativeElement.close();
    this.closed.emit();
  }

  ngOnDestroy() {
    this.dialog().nativeElement.close();
  }
}

@Component({
  selector: 'app-confirmation',
  imports: [Modal, ButtonDirective],
  template: `
    @if (question(); as q) {
      <app-modal heading="Подтверждение" (closed)="answer(false)">
        <p>{{ q.message }}</p>
        <div class="actions">
          <button pButton type="button" autofocus (click)="answer(false)">Отмена</button>
          <button pButton type="button" (click)="answer(true)">{{ q.label }}</button>
        </div>
      </app-modal>
    }
  `,
})
export class Confirmation {
  protected readonly question = signal<{
    message: string;
    label: string;
    resolve: (value: boolean) => void;
  } | null>(null);

  ask(message: string, label = 'Подтвердить') {
    return new Promise<boolean>((resolve) => this.question.set({ message, label, resolve }));
  }

  protected answer(value: boolean) {
    this.question()?.resolve(value);
    this.question.set(null);
  }
}
