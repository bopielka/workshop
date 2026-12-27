import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  input,
} from '@angular/core';
import { Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { AppleFooterComponent } from '@/app/ui-new/apple-footer';
import { AppleNavbarComponent } from '@/app/ui-new/apple-navbar';

/** The frame of every /ui-new page: its own navbar and footer (app.html hides the usual ones). */
@Component({
  selector: 'app-apple-page',
  imports: [TranslatePipe, AppleFooterComponent, AppleNavbarComponent],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-page.html',
})
export class ApplePageComponent {
  title = input.required<string>();

  constructor() {
    // these pages are long: one opened from the middle of another starts at its top, but going back
    // is left to the browser
    const element = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
    if (inject(Router).currentNavigation()?.trigger !== 'popstate') {
      afterNextRender(() => element.scrollIntoView());
    }
  }
}
