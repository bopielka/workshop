import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzColDirective, NzRowDirective } from 'ng-zorro-antd/grid';
import { HomeComponent } from '@/app/views/home-component/home-component';
import { AppleCarComponent } from '@/app/ui-new/apple-car';
import { ApplePageComponent } from '@/app/ui-new/apple-page';

/** The homepage in the /ui-new look. */
@Component({
  selector: 'app-apple-home',
  imports: [
    RouterLink,
    TranslatePipe,
    NzAlertComponent,
    NzButtonComponent,
    NzRowDirective,
    NzColDirective,
    AppleCarComponent,
    ApplePageComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-home.html',
})
export class AppleHomeComponent extends HomeComponent {}
