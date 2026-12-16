import { Component, input, ChangeDetectionStrategy } from '@angular/core';
import { NzCardComponent } from 'ng-zorro-antd/card';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzTypographyComponent } from 'ng-zorro-antd/typography';

@Component({
  selector: 'app-page-wrapper',
  imports: [NzCardComponent, NzFlexDirective, NzTypographyComponent],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './page-wrapper.html',
})
export class PageWrapperComponent {
  title = input('');
}
