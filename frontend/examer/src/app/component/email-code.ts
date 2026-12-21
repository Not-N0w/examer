import { Component, computed, input, output } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ButtonDirective } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { map, timer } from 'rxjs';

export const codeErrors = {
  409: 'Логин или почта уже заняты.',
  422: 'Код не подошёл. Проверьте его или запросите новый.',
  429: 'Повторно запросить код можно через минуту.',
  503: 'Не удалось отправить письмо. Попробуйте позже.',
};

@Component({
  selector: 'app-email-code',
  imports: [FormsModule, ButtonDirective, InputText],
  template: `
    <form (ngSubmit)="verify.emit(code.value)" ngNativeValidate>
      <div role="status">
        Код отправлен на <strong>{{ email() }}</strong>. Он действует 10 минут.
      </div>
      <label for="code">Код из письма</label>
      <input
        pInputText
        #code
        id="code"
        required
        inputmode="numeric"
        pattern="[0-9]{6}"
        title="Введите шесть цифр из письма"
        maxlength="6"
        autocomplete="one-time-code"
        placeholder="000000"
        [readOnly]="busy()"
      />
      <button pButton class="primary" type="submit" [disabled]="busy()">Подтвердить почту</button>
      <button
        class="resend"
        type="button"
        [disabled]="busy() || seconds() > 0"
        (click)="code.value = ''; resend.emit()"
      >
        Отправить код ещё раз
        @if (seconds()) {
          через {{ seconds() }} с
        }
      </button>
    </form>
  `,
  styles: `
    form {
      display: grid;
      gap: 14px;
      overflow-wrap: anywhere;
    }
    label {
      font-weight: 800;
    }
    input {
      min-width: 0;
      padding: 12px;
      border: 2px solid var(--ink);
      border-radius: 12px;
      letter-spacing: 0.3em;
      font-size: 20px;
    }
    .resend {
      border: 0;
      background: none;
      color: var(--accent);
      padding: 0;
    }
    .resend:disabled {
      color: #565e6e;
      cursor: default;
    }
  `,
})
export class EmailCode {
  readonly email = input.required<string>();
  readonly sentAt = input.required<number>();
  readonly busy = input.required<boolean>();
  readonly verify = output<string>();
  readonly resend = output<void>();
  private readonly now = toSignal(timer(0, 1000).pipe(map(() => performance.now())), {
    initialValue: performance.now(),
  });
  protected readonly seconds = computed(() =>
    Math.max(0, Math.min(60, Math.ceil((this.sentAt() + 60000 - this.now()) / 1000))),
  );
}
