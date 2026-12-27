import {
  afterNextRender,
  Component,
  DOCUMENT,
  ElementRef,
  inject,
  Injector,
  signal,
  viewChild,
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
  private nzI18n = inject(NzI18nService);
  private injector = inject(Injector);
  private content = viewChild.required<unknown, ElementRef<HTMLElement>>('content', {
    read: ElementRef,
  });
  /** How far each visited page was scrolled, by the id of the navigation that opened it. */
  private scrolled = new Map<number, number>();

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
    this.translate.onLangChange.subscribe(({ lang }) => {
      this.nzI18n.setLocale(lang === 'en' ? en_US : pl_PL);
      document.documentElement.lang = lang;
    });
    this.translate.use('pl');

    let restored: number | undefined;
    router.events.subscribe((event) => {
      if (event instanceof NavigationStart) {
        this.loading.set(true);
        const left = router.lastSuccessfulNavigation();
        if (left)
          this.scrolled.set(
            left.id,
            this.scrollers().reduce((sum, e) => sum + e.scrollTop, 0),
          );
        restored = event.restoredState?.navigationId;
      }
      if (event instanceof NavigationEnd) {
        // a page opened from the middle of a list starts at its top; going back returns to the place
        const top = this.scrolled.get(restored ?? -1) ?? 0;
        afterNextRender(() => this.scrollers().forEach((e) => (e.scrollTop = top)), {
          injector: this.injector,
        });
      }
      if (
        event instanceof NavigationEnd ||
        event instanceof NavigationCancel ||
        event instanceof NavigationError
      ) {
        this.loading.set(false);
      }
    });
  }

  /** What scrolls: the content on wide screens, the whole page on phones (the other one stays 0). */
  private scrollers(): Element[] {
    return [this.content().nativeElement, document.documentElement];
  }
}
