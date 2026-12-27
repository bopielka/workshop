import {
  Component,
  ElementRef,
  inject,
  signal,
  viewChild,
  ChangeDetectionStrategy,
} from '@angular/core';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { carImageUrl } from '@/app/api/car/car-http-client';
import { ContactPillComponent } from '@/app/shared/components/contact-pill/contact-pill';
import { CarListComponent } from '@/app/views/car-list-component/car-list-component';
import { PageWrapperComponent } from '@/app/layout/page-wrapper/page-wrapper';
import { CarCardDto } from '@/app/domain/dto/CarCardDto';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzEmptyComponent } from 'ng-zorro-antd/empty';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzTypographyComponent } from 'ng-zorro-antd/typography';

@Component({
  selector: 'app-home-component',
  imports: [
    CurrencyPipe,
    DecimalPipe,
    TranslatePipe,
    PageWrapperComponent,
    ContactPillComponent,
    CarListComponent,
    RouterLink,
    NzAlertComponent,
    NzButtonComponent,
    NzEmptyComponent,
    NzIconDirective,
    NzFlexDirective,
    NzTypographyComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './home-component.html',
})
export class HomeComponent {
  /** The recommended cars; null when they could not be loaded. */
  protected cars: CarCardDto[] | null = inject(ActivatedRoute).snapshot.data['cars'];
  protected readonly carImageUrl = carImageUrl;
  protected index = signal(0);
  private track = viewChild<ElementRef<HTMLElement>>('track');

  /** Scrolls to a car; before the first one is the last one, and the other way round. */
  protected show(index: number): void {
    const track = this.track()?.nativeElement;
    const slide = track?.children[(index + track.children.length) % track.children.length];
    if (slide) track.scrollTo({ left: (slide as HTMLElement).offsetLeft });
  }

  protected onScroll(): void {
    const track = this.track()!.nativeElement;
    this.index.set(Math.round((track.scrollLeft / track.scrollWidth) * track.children.length));
  }
}
