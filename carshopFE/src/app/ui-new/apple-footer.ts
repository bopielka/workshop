import { ChangeDetectionStrategy, Component } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { FooterComponent } from '@/app/layout/footer-component/footer-component';

/** The app's footer (contact, author, version) in the /ui-new look. */
@Component({
  selector: 'app-apple-footer',
  imports: [TranslatePipe, NzIconDirective],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-footer.html',
})
export class AppleFooterComponent extends FooterComponent {}
