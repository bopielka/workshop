import {
  afterNextRender,
  Component,
  ElementRef,
  inject,
  Injector,
  input,
  output,
  TemplateRef,
  viewChild,
  ChangeDetectionStrategy,
} from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzEmptyComponent } from 'ng-zorro-antd/empty';
import { NzPaginationComponent } from 'ng-zorro-antd/pagination';
import { NzSpinComponent } from 'ng-zorro-antd/spin';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzColDirective, NzRowDirective } from 'ng-zorro-antd/grid';
import { CarCardComponent } from '@/app/shared/components/car-card-component/car-card-component';
import { SearchBarComponent } from '@/app/shared/components/search-bar/search-bar';
import { CarCardDto } from '@/app/domain/dto/CarCardDto';

@Component({
  selector: 'app-cars-grid',
  imports: [
    NgTemplateOutlet,
    TranslatePipe,
    NzAlertComponent,
    NzEmptyComponent,
    NzPaginationComponent,
    NzSpinComponent,
    NzFlexDirective,
    NzRowDirective,
    NzColDirective,
    CarCardComponent,
    SearchBarComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './cars-grid.html',
})
export class CarsGridComponent {
  cars = input.required<CarCardDto[]>();
  isLoading = input<boolean>(false);
  isError = input<boolean>(false);
  totalRecordCount = input<number>(0);
  pageSize = input<number>(10);
  /** Left out: no pagers (the page loads the next cars itself). */
  currentPage = input<number>();
  cardActionsTpl = input<TemplateRef<{ $implicit: CarCardDto }> | null>(null);
  /** Extra filters shown next to the search bar. */
  filtersTpl = input<TemplateRef<unknown> | null>(null);

  pageChange = output<number>();
  searchChange = output<string>();

  private readonly top = viewChild.required<ElementRef<HTMLElement>>('top');

  private readonly injector = inject(Injector);

  // The bottom pager is used after scrolling down: the new page is shown from its beginning. The
  // scroll waits for the new page: a longer page rendered mid-scroll would carry the view along.
  protected onBottomPageChange(page: number): void {
    this.pageChange.emit(page);
    afterNextRender(
      () => this.top().nativeElement.scrollIntoView({ behavior: 'smooth', block: 'start' }),
      { injector: this.injector },
    );
  }
}
