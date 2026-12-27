import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
  provideZoneChangeDetection,
} from '@angular/core';
import { provideRouter, TitleStrategy } from '@angular/router';
import { provideTanStackQuery, QueryClient } from '@tanstack/angular-query-experimental';

import { routes } from '@/app/app.routes';
import { HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { pl_PL, provideNzI18n } from 'ng-zorro-antd/i18n';
import { registerLocaleData } from '@angular/common';
import en from '@angular/common/locales/en';
import pl from '@angular/common/locales/pl';
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';
import { provideTranslateService } from '@ngx-translate/core';
import { AuthService } from '@/app/shared/services/auth.service';
import { sessionExpiredInterceptor } from '@/app/shared/services/session-expired.interceptor';
import { PageTitleStrategy } from '@/app/shared/services/page-title.strategy';

registerLocaleData(en);
registerLocaleData(pl);

/** Three more tries, but not after a refusal (4xx): a missing car will not appear on retry. */
const retry = (failures: number, error: Error): boolean =>
  failures < 3 &&
  !(error instanceof HttpErrorResponse && error.status >= 400 && error.status < 500);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes),
    // translated browser tab titles
    { provide: TitleStrategy, useExisting: PageTitleStrategy },
    // XSRF protection is on by default: the XSRF-TOKEN cookie goes back as the X-XSRF-TOKEN header
    provideHttpClient(withInterceptors([sessionExpiredInterceptor])),
    // know who is logged in before the first route is resolved (an unreachable backend = nobody)
    provideAppInitializer(() =>
      inject(AuthService)
        .refresh()
        .catch(() => undefined),
    ),
    provideNzI18n(pl_PL),
    provideAnimationsAsync(),
    provideTranslateService({ fallbackLang: 'pl', lang: 'pl' }),
    // staleTime: what a resolver has just loaded is not asked for again by the page it opens
    provideTanStackQuery(
      new QueryClient({ defaultOptions: { queries: { retry, staleTime: 5000 } } }),
    ),
  ],
};
