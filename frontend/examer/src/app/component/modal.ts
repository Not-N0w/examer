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
      <ng-content />
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
    </dialog>
  `,
  styles: `
    dialog {
      width: min(520px, 100% - 32px);
      max-height: 90dvh;
      overflow-wrap: anywhere;
      overscroll-behavior: contain;
    }
    dialog::backdrop {
      background: #20232b66;
    }
    header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
      margin-bottom: 20px;
    }
    button {
      background: transparent;
      border: none;
      border-radius: 8px;
      padding: 8px;
      color: inherit;
    }
    button:hover {
      background: #eef0f4;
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
