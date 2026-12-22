import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CarCardComponent } from '@/app/shared/components/car-card-component/car-card-component';
import { TranslatePipe } from '@ngx-translate/core';
import { ContactPillComponent } from '@/app/shared/components/contact-pill/contact-pill';
import { PageWrapperComponent } from '@/app/layout/page-wrapper/page-wrapper';
import { CarCardDto } from '@/app/domain/dto/CarCardDto';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzColDirective, NzRowDirective } from 'ng-zorro-antd/grid';

@Component({
  selector: 'app-home-component',
  imports: [
    CarCardComponent,
    TranslatePipe,
    PageWrapperComponent,
    ContactPillComponent,
    RouterLink,
    NzAlertComponent,
    NzButtonComponent,
    NzIconDirective,
    NzFlexDirective,
    NzRowDirective,
    NzColDirective,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './home-component.html',
})
export class HomeComponent {
  protected cars: CarCardDto[] | null = inject(ActivatedRoute).snapshot.data['cars'];
}
