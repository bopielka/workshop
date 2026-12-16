import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Title } from '@angular/platform-browser';
import { provideRouter, Router, RouterOutlet, TitleStrategy } from '@angular/router';
import { TranslateService } from '@ngx-translate/core';
import { bindPageTitle, PageTitleStrategy } from './page-title.strategy';

@Component({ template: '' })
class PlainPage {}

@Component({ template: '' })
class CarPage {
  constructor() {
    bindPageTitle(() => 'Ford Mustang');
  }
}

@Component({ imports: [RouterOutlet], template: '<router-outlet />' })
class Host {}

describe('PageTitleStrategy', () => {
  let router: Router;
  let title: Title;
  let translate: TranslateService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'cars', title: 'all_cars', component: PlainPage },
          { path: 'cars/7', component: CarPage },
          { path: 'home', component: PlainPage },
        ]),
        { provide: TitleStrategy, useExisting: PageTitleStrategy },
      ],
    });
    translate = TestBed.inject(TranslateService);
    translate.setTranslation('pl', { app_title: 'Samochody', all_cars: 'Wszystkie samochody' });
    translate.setTranslation('en', { app_title: 'Cars', all_cars: 'All cars' });
    translate.use('pl');
    router = TestBed.inject(Router);
    title = TestBed.inject(Title);
    TestBed.createComponent(Host);
  });

  const go = async (url: string) => {
    await router.navigateByUrl(url);
    TestBed.tick();
  };

  it('translates the route title and follows the language', async () => {
    await go('/cars');
    expect(title.getTitle()).toBe('Wszystkie samochody | Samochody');

    translate.use('en');
    TestBed.tick();
    expect(title.getTitle()).toBe('All cars | Cars');
  });

  it('shows only the app title for a route without one', async () => {
    await go('/home');
    expect(title.getTitle()).toBe('Samochody');
  });

  it('lets a page set its own title until it is left', async () => {
    await go('/cars/7');
    expect(title.getTitle()).toBe('Ford Mustang | Samochody');

    await go('/cars');
    expect(title.getTitle()).toBe('Wszystkie samochody | Samochody');
  });
});
