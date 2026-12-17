import {
  Component,
  ElementRef,
  input,
  output,
  TemplateRef,
  viewChild,
  ChangeDetectionStrategy,
} from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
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
  totalRecordCount = input<number>(0);
  pageSize = input<number>(10);
  currentPage = input<number>(1);
  cardActionsTpl = input<TemplateRef<{ $implicit: CarCardDto }> | null>(null);

  pageChange = output<number>();
  searchChange = output<string>();

  private readonly top = viewChild.required<ElementRef<HTMLElement>>('top');

  // The bottom pager is used after scrolling down: the new page is shown from its beginning.
  protected onBottomPageChange(page: number): void {
    this.pageChange.emit(page);
    this.top().nativeElement.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
}
