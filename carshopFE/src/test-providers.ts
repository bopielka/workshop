import { EnvironmentProviders, Provider } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import pl from '@angular/common/locales/pl';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { provideTanStackQuery, QueryClient } from '@tanstack/angular-query-experimental';

// the app registers it in app.config.ts (prices and mileage are formatted for "pl")
registerLocaleData(pl);

/** Providers of every unit test (angular.json: test.options.providersFile); no real HTTP calls. */
const testProviders: (Provider | EnvironmentProviders)[] = [
  provideHttpClient(),
  provideHttpClientTesting(),
  provideRouter([]),
  provideTranslateService({ fallbackLang: 'pl', lang: 'pl' }),
  provideTanStackQuery(new QueryClient({ defaultOptions: { queries: { retry: false } } })),
];

export default testProviders;
