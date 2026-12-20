import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { routes } from './app.routes';
import { authInterceptor } from './service/auth.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([authInterceptor])),
    providePrimeNG({
      translation: {
        firstDayOfWeek: 1,
        dayNames: 'Воскресенье Понедельник Вторник Среда Четверг Пятница Суббота'.split(' '),
        dayNamesMin: 'Вс Пн Вт Ср Чт Пт Сб'.split(' '),
        dayNamesShort: 'Вс Пн Вт Ср Чт Пт Сб'.split(' '),
        monthNames:
          'Январь Февраль Март Апрель Май Июнь Июль Август Сентябрь Октябрь Ноябрь Декабрь'.split(
            ' ',
          ),
        monthNamesShort: 'Янв Фев Мар Апр Май Июн Июл Авг Сен Окт Ноя Дек'.split(' '),
        chooseDate: 'Выбрать дату',
        chooseMonth: 'Выбрать месяц',
        chooseYear: 'Выбрать год',
        prevMonth: 'Предыдущий месяц',
        nextMonth: 'Следующий месяц',
        prevYear: 'Предыдущий год',
        nextYear: 'Следующий год',
      },
      theme: { preset: Aura, options: { darkModeSelector: false, cssLayer: true } },
    }),
  ],
};
