import { Component, input, ChangeDetectionStrategy } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { NzCardComponent } from 'ng-zorro-antd/card';
import { NzSpinComponent } from 'ng-zorro-antd/spin';

/**
 * Covers the whole page, the navigation too, while a listing is saved: uploading many photos takes
 * a while. Show it with `@if (mutation.isPending())`.
 */
@Component({
  selector: 'app-saving-overlay',
  imports: [TranslatePipe, NzCardComponent, NzSpinComponent],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './saving-overlay.html',
})
export class SavingOverlayComponent {
  /** What is going on, already translated. */
  text = input.required<string>();
}
