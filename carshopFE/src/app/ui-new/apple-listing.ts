import { ChangeDetectionStrategy, Component } from '@angular/core';
import { CurrencyPipe, DecimalPipe, LowerCasePipe, NgTemplateOutlet } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzModalModule } from 'ng-zorro-antd/modal';
import { NzSpinComponent } from 'ng-zorro-antd/spin';
import { ViewCarComponent } from '@/app/views/view-car-component/view-car-component';
import { AppleGalleryComponent } from '@/app/ui-new/apple-gallery';
import { ApplePageComponent } from '@/app/ui-new/apple-page';

/** One car's listing in the /ui-new look. */
@Component({
  selector: 'app-apple-listing',
  imports: [
    CurrencyPipe,
    DecimalPipe,
    LowerCasePipe,
    NgTemplateOutlet,
    TranslatePipe,
    NzButtonComponent,
    NzModalModule,
    NzSpinComponent,
    AppleGalleryComponent,
    ApplePageComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-listing.html',
})
export class AppleListingComponent extends ViewCarComponent {
  protected override readonly homeUrl = '/ui-new';
}
