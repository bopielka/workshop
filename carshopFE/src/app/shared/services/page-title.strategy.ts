import { DestroyRef, effect, inject, Injectable, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { RouterStateSnapshot, TitleStrategy } from '@angular/router';
import { TranslateService } from '@ngx-translate/core';

/**
 * The browser tab title: "<page> | <app_title>", translated, and updated on a language change.
 * - a route names its page with a translation key: `{ path: 'cars', title: 'all_cars', ... }`
 * - a page whose name is not fixed (a car) sets it with `bindPageTitle()`
 * - without either, the tab shows only `app_title`
 */
@Injectable({ providedIn: 'root' })
export class PageTitleStrategy extends TitleStrategy {
  private title = inject(Title);
  private translate = inject(TranslateService);
  private routeKey = signal<string | undefined>(undefined);
  private pageText = signal<string | null>(null);

  constructor() {
    super();
    effect(() => {
      this.translate.currentLang(); // re-translate when the language changes
      const key = this.routeKey();
      const page = this.pageText() ?? (key ? this.translate.instant(key) : null);
      const app = this.translate.instant('app_title');
      this.title.setTitle(page ? `${page} | ${app}` : app);
    });
  }

  override updateTitle(snapshot: RouterStateSnapshot): void {
    this.routeKey.set(this.buildTitle(snapshot));
  }

  /** Text shown instead of the route's title (null = back to the route's title). */
  setPageTitle(text: string | null): void {
    this.pageText.set(text);
  }
}

/**
 * For a page whose title comes from data (e.g. the car's name): shows it in the browser tab while
 * the page is open. Call it in the component's constructor or a field initializer.
 */
export function bindPageTitle(text: () => string | null | undefined): void {
  const strategy = inject(PageTitleStrategy);
  effect(() => strategy.setPageTitle(text() || null));
  inject(DestroyRef).onDestroy(() => strategy.setPageTitle(null));
}
