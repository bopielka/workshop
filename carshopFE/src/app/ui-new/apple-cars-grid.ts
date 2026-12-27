import { ChangeDetectionStrategy, Component } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzColDirective, NzRowDirective } from 'ng-zorro-antd/grid';
import { NzPaginationComponent } from 'ng-zorro-antd/pagination';
import { NzSpinComponent } from 'ng-zorro-antd/spin';
import { CarsGridComponent } from '@/app/shared/components/cars-grid/cars-grid';
import { SearchBarComponent } from '@/app/shared/components/search-bar/search-bar';
import { AppleCarComponent } from '@/app/ui-new/apple-car';

/** The app's grid of cars (search, filters, pagers) in the /ui-new look. */
@Component({
  selector: 'app-apple-cars-grid',
  imports: [
    NgTemplateOutlet,
    TranslatePipe,
    NzAlertComponent,
    NzColDirective,
    NzRowDirective,
    NzPaginationComponent,
    NzSpinComponent,
    SearchBarComponent,
    AppleCarComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-cars-grid.html',
})
export class AppleCarsGridComponent extends CarsGridComponent {}
