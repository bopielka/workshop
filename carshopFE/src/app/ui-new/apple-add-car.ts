import { ChangeDetectionStrategy, Component } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzFormDirective } from 'ng-zorro-antd/form';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { CarFormFieldsComponent } from '@/app/shared/components/car-form-fields/car-form-fields';
import { SavingOverlayComponent } from '@/app/shared/components/saving-overlay/saving-overlay';
import { AddCarComponent } from '@/app/views/add-car-component/add-car-component';
import { ApplePageComponent } from '@/app/ui-new/apple-page';

/** A new listing in the /ui-new look. */
@Component({
  selector: 'app-apple-add-car',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    NzButtonComponent,
    NzFormDirective,
    NzIconDirective,
    CarFormFieldsComponent,
    SavingOverlayComponent,
    ApplePageComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-add-car.html',
})
export class AppleAddCarComponent extends AddCarComponent {
  protected override readonly manageUrl = '/ui-new/manage-cars';
}
