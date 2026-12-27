import { Location } from '@angular/common';
import {
  Component,
  DOCUMENT,
  effect,
  inject,
  signal,
  ChangeDetectionStrategy,
} from '@angular/core';
import { TranslateService } from '@ngx-translate/core';
import polishTranslation from '@/app/shared/i18n/pl.json';
import englishTranslation from '@/app/shared/i18n/en.json';
import { NavbarComponent } from '@/app/layout/navbar-component/navbar-component';
import { FooterComponent } from '@/app/layout/footer-component/footer-component';
import {
  NavigationCancel,
  NavigationEnd,
  NavigationError,
  NavigationStart,
  Router,
  RouterOutlet,
} from '@angular/router';
import { isUiNew } from '@/app/ui-new/ui-new';
import { NzSpinComponent } from 'ng-zorro-antd/spin';
import { NzContentComponent, NzLayoutComponent } from 'ng-zorro-antd/layout';
import { en_US, NzI18nService, pl_PL } from 'ng-zorro-antd/i18n';

@Component({
  selector: 'app-root',
  imports: [
    NavbarComponent,
    FooterComponent,
    RouterOutlet,
    NzSpinComponent,
    NzLayoutComponent,
    NzContentComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './app.html',
})
export class App {
  protected loading = signal(false);
  /** From the address, so that the usual navbar does not flash before the first navigation ends. */
  protected uiNew = signal(isUiNew(inject(Location).path()));
  private nzI18n = inject(NzI18nService);

  constructor(
    private translate: TranslateService,
    router: Router,
  ) {
    this.translate.addLangs(['pl', 'en']);
    this.translate.setTranslation('pl', polishTranslation);
    this.translate.setTranslation('en', englishTranslation);
    this.translate.setFallbackLang('pl');
    // keep ng-zorro's built-in texts (pagination, empty states, confirm buttons) and the page's
    // language, as screen readers and translators see it, in the UI language
    const document = inject(DOCUMENT);
    // on the body, so that dialogs, dropdowns and messages get the look too
    effect(() => document.body.classList.toggle('apple', this.uiNew()));
    this.translate.onLangChange.subscribe(({ lang }) => {
      this.nzI18n.setLocale(lang === 'en' ? en_US : pl_PL);
      document.documentElement.lang = lang;
    });
    this.translate.use('pl');

    router.events.subscribe((event) => {
      if (event instanceof NavigationStart) this.loading.set(true);
      if (event instanceof NavigationEnd) this.uiNew.set(isUiNew(event.urlAfterRedirects));
      if (
        event instanceof NavigationEnd ||
        event instanceof NavigationCancel ||
        event instanceof NavigationError
      ) {
        this.loading.set(false);
      }
    });
  }
}
