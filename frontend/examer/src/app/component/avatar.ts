import { HttpClient } from '@angular/common/http';
import { Component, effect, inject, input, signal } from '@angular/core';

@Component({
  selector: 'app-avatar',
  template: `
    @if (image(); as src) {
      <img [src]="src" alt="" (error)="image.set(null)" />
    } @else {
      <span aria-hidden="true">{{ login().slice(0, 1).toUpperCase() }}</span>
    }
  `,
  styles: `
    :host {
      display: inline-grid;
      place-items: center;
      width: var(--avatar-size, 38px);
      height: var(--avatar-size, 38px);
      flex: none;
      overflow: hidden;
      border: 2px solid var(--ink);
      border-radius: 50%;
      background: #ffd057;
      color: var(--ink);
      font-size: calc(var(--avatar-size, 38px) * 0.45);
      font-weight: 800;
    }
    img {
      display: block;
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  `,
})
export class Avatar {
  readonly login = input.required<string>();
  readonly avatarKey = input.required<string | null>();
  readonly url = input('/api/auth/me/avatar');
  protected readonly image = signal<string | null>(null);
  private readonly http = inject(HttpClient);

  constructor() {
    effect((onCleanup) => {
      this.image.set(null);
      if (!this.avatarKey()) return;
      let objectUrl: string | undefined;
      const request = this.http.get(this.url(), { responseType: 'blob' }).subscribe({
        next: (file) => {
          objectUrl = URL.createObjectURL(file);
          this.image.set(objectUrl);
        },
        error: () => this.image.set(null),
      });
      onCleanup(() => {
        request.unsubscribe();
        if (objectUrl) URL.revokeObjectURL(objectUrl);
      });
    });
  }
}
