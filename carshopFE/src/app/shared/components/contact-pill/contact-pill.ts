import { Component, ChangeDetectionStrategy } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzCardComponent } from 'ng-zorro-antd/card';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzTypographyComponent } from 'ng-zorro-antd/typography';

@Component({
  selector: 'app-contact-pill',
  imports: [
    TranslatePipe,
    NzIconDirective,
    NzCardComponent,
    NzFlexDirective,
    NzTypographyComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './contact-pill.html',
})
export class ContactPillComponent {}
