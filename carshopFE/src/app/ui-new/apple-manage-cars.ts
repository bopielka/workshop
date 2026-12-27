import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzModalModule } from 'ng-zorro-antd/modal';
import { NzTooltipDirective } from 'ng-zorro-antd/tooltip';
import { ManageCarsComponent } from '@/app/views/manage-cars-component/manage-cars-component';
import { AppleCarsGridComponent } from '@/app/ui-new/apple-cars-grid';
import { ApplePageComponent } from '@/app/ui-new/apple-page';

/** The administrator's list of listings in the /ui-new look. */
@Component({
  selector: 'app-apple-manage-cars',
  imports: [
    RouterLink,
    TranslatePipe,
    NzButtonComponent,
    NzIconDirective,
    NzModalModule,
    NzTooltipDirective,
    AppleCarsGridComponent,
    ApplePageComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-manage-cars.html',
})
export class AppleManageCarsComponent extends ManageCarsComponent {}
