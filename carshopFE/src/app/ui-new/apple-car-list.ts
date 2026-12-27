import { ChangeDetectionStrategy, Component } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { NzColDirective, NzRowDirective } from 'ng-zorro-antd/grid';
import { NzSliderComponent } from 'ng-zorro-antd/slider';
import { CarListComponent } from '@/app/views/car-list-component/car-list-component';
import { AppleCarsGridComponent } from '@/app/ui-new/apple-cars-grid';
import { ApplePageComponent } from '@/app/ui-new/apple-page';

/** The list of all cars in the /ui-new look. */
@Component({
  selector: 'app-apple-car-list',
  imports: [
    DecimalPipe,
    FormsModule,
    TranslatePipe,
    NzColDirective,
    NzRowDirective,
    NzSliderComponent,
    AppleCarsGridComponent,
    ApplePageComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-car-list.html',
})
export class AppleCarListComponent extends CarListComponent {
  // as high as the search bar; where it is too narrow the slider goes under the values
  protected override readonly pill =
    'flex min-h-11 items-center gap-4 rounded-[22px] border border-solid border-apple-hairline ' +
    'bg-apple-canvas px-5 text-apple-caption @max-[22.5rem]:flex-col ' +
    '@max-[22.5rem]:items-stretch @max-[22.5rem]:gap-1 @max-[22.5rem]:pt-2 @max-[22.5rem]:pb-4';
}
