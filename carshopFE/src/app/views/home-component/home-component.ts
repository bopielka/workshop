import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { ContactPillComponent } from '@/app/shared/components/contact-pill/contact-pill';
import { CarCarouselComponent } from '@/app/shared/components/car-carousel/car-carousel';
import { CarListComponent } from '@/app/views/car-list-component/car-list-component';
import { PageWrapperComponent } from '@/app/layout/page-wrapper/page-wrapper';
import { CarCardDto } from '@/app/domain/dto/CarCardDto';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzEmptyComponent } from 'ng-zorro-antd/empty';
import { NzFlexDirective } from 'ng-zorro-antd/flex';

@Component({
  selector: 'app-home-component',
  imports: [
    TranslatePipe,
    PageWrapperComponent,
    ContactPillComponent,
    CarCarouselComponent,
    CarListComponent,
    NzAlertComponent,
    NzEmptyComponent,
    NzFlexDirective,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './home-component.html',
})
export class HomeComponent {
  /** The recommended cars; null when they could not be loaded. */
  protected cars: CarCardDto[] | null = inject(ActivatedRoute).snapshot.data['cars'];
}
