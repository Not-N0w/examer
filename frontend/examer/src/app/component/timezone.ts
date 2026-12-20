import { Component, computed, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Select } from 'primeng/select';

const cities: Record<string, string> = {
  'Europe/Moscow': 'Москва',
  'Europe/Kaliningrad': 'Калининград',
  'Europe/Samara': 'Самара',
  'Asia/Yekaterinburg': 'Екатеринбург',
  'Asia/Omsk': 'Омск',
  'Asia/Novosibirsk': 'Новосибирск',
  'Asia/Krasnoyarsk': 'Красноярск',
  'Asia/Irkutsk': 'Иркутск',
  'Asia/Yakutsk': 'Якутск',
  'Asia/Vladivostok': 'Владивосток',
  'Asia/Magadan': 'Магадан',
  'Asia/Kamchatka': 'Камчатка',
};

@Component({
  selector: 'app-timezone',
  imports: [FormsModule, Select],
  template: `
    <label for="timezone">Часовой пояс</label>
    <p-select
      inputId="timezone"
      [options]="zones()"
      optionLabel="label"
      optionValue="value"
      [ngModel]="value()"
      (ngModelChange)="value.set($event)"
      [ngModelOptions]="{ standalone: true }"
      [disabled]="disabled()"
      [filter]="true"
      filterBy="label"
      filterPlaceholder="Поиск города"
      emptyFilterMessage="Часовой пояс не найден"
      appendTo="body"
    />
    @if (detected !== value()) {
      <button type="button" [disabled]="disabled()" (click)="value.set(detected)">
        Использовать пояс устройства ({{ detected }})
      </button>
    }
  `,
  styles: `
    :host {
      display: grid;
      min-width: 0;
      gap: 8px;
    }
    label {
      font-size: 17px;
      font-weight: 800;
    }
    p-select {
      min-width: 0;
      width: 100%;
      border: 2px solid var(--ink);
      border-radius: 12px;
      background: #fafbfd;
      padding: 4px;
    }
    button {
      color: var(--accent);
      border: 0;
      background: none;
      text-align: left;
      padding: 0;
      font-size: 14px;
    }
  `,
})
export class Timezone {
  readonly value = model.required<string>();
  readonly disabled = input(false);
  protected readonly detected = Intl.DateTimeFormat().resolvedOptions().timeZone || 'Europe/Moscow';
  protected readonly zones = computed(() => {
    const names = new Set([
      ...Object.keys(cities),
      'UTC',
      this.detected,
      ...Intl.supportedValuesOf('timeZone'),
      this.value(),
    ]);
    return Array.from(names, (value) => ({
      value,
      label: cities[value] ? cities[value] + ' · ' + value : value,
    }));
  });
}
