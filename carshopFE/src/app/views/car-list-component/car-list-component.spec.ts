import { TestBed } from '@angular/core/testing';
import { HttpTestingController, TestRequest } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { CarListComponent } from './car-list-component';

const cars = (count: number, firstId: number) =>
  Array.from({ length: count }, (_, i) => ({ id: firstId + i, make: 'BMW', images: [] }));

describe('CarListComponent', () => {
  // jsdom has no layout: the end of the list is always near
  beforeEach(() => {
    vi.stubGlobal(
      'IntersectionObserver',
      class {
        constructor(private callback: (entries: { isIntersecting: boolean }[]) => void) {}
        observe() {
          setTimeout(() => this.callback([{ isIntersecting: true }]));
        }
        disconnect() {
          this.callback = () => undefined;
        }
      },
    );
  });
  afterEach(() => vi.unstubAllGlobals());

  it('gives a visitor all the cars while scrolling, and says when none was found', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'cars', component: CarListComponent }])],
    });
    const http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create('/cars');
    const page = harness.routeNativeElement!;
    const shown = () => page.querySelectorAll('app-car-card-component').length;
    const request = (params: string): Promise<TestRequest> =>
      vi.waitFor(
        () => {
          harness.detectChanges();
          return http.expectOne(`/api/cars?${params}`);
        },
        { timeout: 3000 },
      );
    const shows = (check: () => void) =>
      vi.waitFor(() => {
        harness.detectChanges();
        check();
      });

    (await request('page=0&size=12')).flush({ totalRecordCount: 15, resources: cars(12, 1) });
    await shows(() => expect(shown()).toBe(12));
    (await request('page=1&size=12')).flush({ totalRecordCount: 15, resources: cars(3, 13) });
    await shows(() => expect(shown()).toBe(15));

    const search = page.querySelector<HTMLInputElement>('app-search-bar input')!;
    search.value = 'Trabant';
    search.dispatchEvent(new Event('input'));
    (await request('page=0&size=12&search=Trabant')).flush({ totalRecordCount: 0, resources: [] });
    await shows(() => {
      expect(shown()).toBe(0);
      expect(page.textContent).toContain('no_cars_found');
    });
    // nothing more is asked for once everything is there
    http.expectNone((r) => r.url === '/api/cars');
  });
});
