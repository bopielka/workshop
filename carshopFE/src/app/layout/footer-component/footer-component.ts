import { Component, ChangeDetectionStrategy } from '@angular/core';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzFooterComponent } from 'ng-zorro-antd/layout';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-footer-component',
  imports: [NzFooterComponent, NzFlexDirective, NzIconDirective, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './footer-component.html',
})
export class FooterComponent {}
