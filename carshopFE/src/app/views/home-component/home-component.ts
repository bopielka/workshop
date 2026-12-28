import { Component, ChangeDetectionStrategy } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { ContactPillComponent } from '@/app/shared/components/contact-pill/contact-pill';
import { CarCarouselComponent } from '@/app/shared/components/car-carousel/car-carousel';
import { CarListComponent } from '@/app/views/car-list-component/car-list-component';
import { PageWrapperComponent } from '@/app/layout/page-wrapper/page-wrapper';
import { injectRecommendedCarsQuery } from '@/app/api/car/car-service';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzEmptyComponent } from 'ng-zorro-antd/empty';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzSpinComponent } from 'ng-zorro-antd/spin';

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
    NzSpinComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './home-component.html',
})
export class HomeComponent {
  protected carsQuery = injectRecommendedCarsQuery();
}
