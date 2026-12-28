import {
  Component,
  computed,
  effect,
  ElementRef,
  linkedSignal,
  signal,
  viewChild,
  ChangeDetectionStrategy,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { debounceTime, Subject } from 'rxjs';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzSpinComponent } from 'ng-zorro-antd/spin';
import { NzSliderComponent } from 'ng-zorro-antd/slider';
import { NzColDirective, NzRowDirective } from 'ng-zorro-antd/grid';
import { PageWrapperComponent } from '@/app/layout/page-wrapper/page-wrapper';
import { CarsGridComponent } from '@/app/shared/components/cars-grid/cars-grid';
import { injectCarRangesQuery, injectCarsInfiniteQuery } from '@/app/api/car/car-service';
import { CarRangeFilter } from '@/app/domain/dto/CarRanges';

type Range = [number, number];

/** How many cars are loaded at a time. */
const PAGE_SIZE = 12;
const MILEAGE_STEP = 1000;

/** The bounds of a slider, or null when there is nothing to choose between. */
const bounds = (min: number | null | undefined, max: number | null | undefined): Range | null =>
  min != null && max != null && min < max ? [min, max] : null;

@Component({
  selector: 'app-car-list-component',
  imports: [
    TranslatePipe,
    DecimalPipe,
    FormsModule,
    NzButtonComponent,
    NzFlexDirective,
    NzIconDirective,
    NzSpinComponent,
    NzSliderComponent,
    NzRowDirective,
    NzColDirective,
    PageWrapperComponent,
    CarsGridComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './car-list-component.html',
})
export class CarListComponent {
  protected readonly mileageStep = MILEAGE_STEP;
  // the search bar's look (styles.css); in a pill too narrow for the label, the values and a slider
  // long enough to drag (360px), the slider goes under
  protected readonly pill =
    'flex min-h-11 items-center gap-3 rounded-[22px] border border-(--primary-4) bg-(--primary-1) ' +
    'px-5 @max-[22.5rem]:flex-col @max-[22.5rem]:items-stretch @max-[22.5rem]:gap-1 ' +
    '@max-[22.5rem]:pt-2 @max-[22.5rem]:pb-3';
  protected searchQuery = signal('');

  private rangesQuery = injectCarRangesQuery();
  protected yearBounds = computed(() =>
    bounds(this.rangesQuery.data()?.minYear, this.rangesQuery.data()?.maxYear),
  );
  // whole steps, so both ends of the slider can be reached
  protected mileageBounds = computed(() => {
    const data = this.rangesQuery.data();
    return bounds(
      data?.minMileage == null ? null : Math.floor(data.minMileage / MILEAGE_STEP) * MILEAGE_STEP,
      data?.maxMileage == null ? null : Math.ceil(data.maxMileage / MILEAGE_STEP) * MILEAGE_STEP,
    );
  });

  // what the sliders show while they are dragged; the list follows when one is let go
  protected years = linkedSignal(() => this.yearBounds());
  protected mileages = linkedSignal(() => this.mileageBounds());
  private rangeFilter = signal<CarRangeFilter>({});

  protected carsQuery = injectCarsInfiniteQuery(
    PAGE_SIZE,
    () => this.searchQuery(),
    () => this.rangeFilter(),
  );
  protected cars = computed(
    () => this.carsQuery.data()?.pages.flatMap((page) => page.resources) ?? [],
  );
  private end = viewChild.required<ElementRef<HTMLElement>>('end');

  // a slider let go starts the countdown again: one request a second after the last change
  private rangeChanges = new Subject<void>();

  constructor() {
    // observed anew after each page, so the next one follows at once when the end is still near;
    // after an error only the button loads more
    effect((onCleanup) => {
      const query = this.carsQuery;
      if (!query.hasNextPage() || query.isFetching() || query.isFetchNextPageError()) return;
      const observer = new IntersectionObserver((entries) => {
        if (entries.some((entry) => entry.isIntersecting)) void query.fetchNextPage();
      });
      observer.observe(this.end().nativeElement);
      onCleanup(() => observer.disconnect());
    });

    this.rangeChanges.pipe(debounceTime(1000), takeUntilDestroyed()).subscribe(() => {
      // a range spanning all the cars does not filter: cars added later still show up
      const narrowed = (value: Range | null, all: Range | null) =>
        value && all && (value[0] > all[0] || value[1] < all[1]) ? value : undefined;
      this.rangeFilter.set({
        years: narrowed(this.years(), this.yearBounds()),
        mileages: narrowed(this.mileages(), this.mileageBounds()),
      });
    });
  }

  protected onRangeChange(): void {
    this.rangeChanges.next();
  }
}
