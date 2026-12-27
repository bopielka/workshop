import { Component, ChangeDetectionStrategy } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { PageWrapperComponent } from '@/app/layout/page-wrapper/page-wrapper';

@Component({
  selector: 'app-contact-pill',
  imports: [TranslatePipe, NzIconDirective, NzFlexDirective, PageWrapperComponent],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './contact-pill.html',
})
export class ContactPillComponent {}
