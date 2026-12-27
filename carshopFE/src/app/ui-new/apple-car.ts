import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { CurrencyPipe, DecimalPipe, NgTemplateOutlet } from '@angular/common';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { NzEmptyComponent } from 'ng-zorro-antd/empty';
import { CarCardComponent } from '@/app/shared/components/car-card-component/car-card-component';

/** The app's car card in the /ui-new look: a small card, or a tile for a car shown large. */
@Component({
  selector: 'app-apple-car',
  imports: [
    CurrencyPipe,
    DecimalPipe,
    NgTemplateOutlet,
    RouterLink,
    TranslatePipe,
    NzEmptyComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-car.html',
})
export class AppleCarComponent extends CarCardComponent {
  look = input<'card' | 'tile' | 'hero'>('card');
}
