import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  input,
  signal,
  viewChild,
  ChangeDetectionStrategy,
} from '@angular/core';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { carImageUrl } from '@/app/api/car/car-http-client';
import { CarCardDto } from '@/app/domain/dto/CarCardDto';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzTypographyComponent } from 'ng-zorro-antd/typography';

/** Cars shown one at a time, going round in both directions. */
@Component({
  selector: 'app-car-carousel',
  imports: [
    CurrencyPipe,
    DecimalPipe,
    TranslatePipe,
    RouterLink,
    NzButtonComponent,
    NzFlexDirective,
    NzIconDirective,
    NzTypographyComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './car-carousel.html',
})
export class CarCarouselComponent {
  cars = input.required<CarCardDto[]>();
  /**
   * The cars with a copy of the last one before the first and of the first one after the last, so
   * that going round the end looks like any other step.
   */
  protected slides = computed(() => {
    const cars = this.cars();
    return cars.length > 1 ? [cars.at(-1)!, ...cars, cars[0]] : cars;
  });
  protected readonly carImageUrl = carImageUrl;
  protected index = signal(0);
  private track = viewChild<ElementRef<HTMLElement>>('track');

  constructor() {
    afterNextRender(() => {
      if (this.slides().length > 1)
        this.track()!.nativeElement.scrollTo({ left: this.slideLeft(1), behavior: 'instant' });
    });
  }

  /** Scrolls to the next (1) or the previous (-1) car. */
  protected move(step: 1 | -1): void {
    this.leaveCopy();
    const track = this.track()!.nativeElement;
    track.scrollTo({ left: this.slideLeft(this.position() + step) });
  }

  protected onScroll(): void {
    const at = this.position();
    const count = this.cars().length;
    this.index.set((at - 1 + count) % count);
    // a copy has fully slid in
    if (Math.abs(this.track()!.nativeElement.scrollLeft - this.slideLeft(at)) < 1) this.leaveCopy();
  }

  /** From the copy of a car at either end jumps, unnoticed, to the car itself. */
  private leaveCopy(): void {
    if (this.slides().length < 2) return;
    const at = this.position();
    const count = this.slides().length - 2;
    const car = at === 0 ? count : at > count ? 1 : at;
    if (car !== at)
      this.track()!.nativeElement.scrollTo({ left: this.slideLeft(car), behavior: 'instant' });
  }

  /** Which of the slides is the closest one. */
  private position(): number {
    const track = this.track()!.nativeElement;
    return Math.round((track.scrollLeft / track.scrollWidth) * track.children.length);
  }

  private slideLeft(slide: number): number {
    return (this.track()!.nativeElement.children[slide] as HTMLElement).offsetLeft;
  }
}
