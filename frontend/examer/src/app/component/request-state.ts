import { DestroyRef, effect, inject, signal, untracked } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Observable } from 'rxjs';
import { AuthService } from '../service/auth.service';

const errors: Record<number, string> = {
  400: 'Проверьте введённые данные.',
  403: 'Недостаточно прав для этого действия.',
  404: 'Данные не найдены.',
  409: 'Данные изменились. Обновите страницу.',
};

export abstract class RequestState {
  private readonly destroyRef = inject(DestroyRef);
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected readonly notice = signal('');

  protected watchStudyTime(load: () => void) {
    const auth = inject(AuthService);
    let previous = '';
    effect(() => {
      const current = auth.studyTime();
      if (current && current !== previous && !this.busy()) {
        previous = current;
        untracked(load);
      }
    });
  }

  protected run<T>(
    request: Observable<T>,
    success: (value: T) => void,
    messages: Record<number, string> = {},
  ) {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.notice.set('');
    request.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (value) => {
        this.busy.set(false);
        success(value);
      },
      error: ({ status }) => {
        this.busy.set(false);
        this.error.set(
          messages[status] ?? errors[status] ?? 'Не удалось выполнить запрос. Попробуйте ещё раз.',
        );
      },
    });
  }
}
