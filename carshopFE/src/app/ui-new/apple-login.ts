import { Component } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import {
  NzFormControlComponent,
  NzFormDirective,
  NzFormItemComponent,
  NzFormLabelComponent,
} from 'ng-zorro-antd/form';
import { NzRowDirective } from 'ng-zorro-antd/grid';
import {
  NzInputDirective,
  NzInputPasswordDirective,
  NzInputWrapperComponent,
} from 'ng-zorro-antd/input';
import { LoginComponent } from '@/app/views/login-component/login-component';
import { ApplePageComponent } from '@/app/ui-new/apple-page';

/** The administrator's login in the /ui-new look. */
@Component({
  selector: 'app-apple-login',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    NzAlertComponent,
    NzButtonComponent,
    NzFormControlComponent,
    NzFormDirective,
    NzFormItemComponent,
    NzFormLabelComponent,
    NzRowDirective,
    NzInputDirective,
    NzInputPasswordDirective,
    NzInputWrapperComponent,
    ApplePageComponent,
  ],
  templateUrl: './apple-login.html',
})
export class AppleLoginComponent extends LoginComponent {
  protected override get defaultTarget(): string {
    return '/ui-new/manage-cars';
  }
}
