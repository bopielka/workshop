import { ChangeDetectionStrategy, Component } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { NzDrawerComponent, NzDrawerContentDirective } from 'ng-zorro-antd/drawer';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NavbarComponent } from '@/app/layout/navbar-component/navbar-component';

/** The app's navbar (same links, language, login) in the /ui-new look. */
@Component({
  selector: 'app-apple-navbar',
  imports: [
    NgTemplateOutlet,
    RouterLink,
    RouterLinkActive,
    TranslatePipe,
    NzDrawerComponent,
    NzDrawerContentDirective,
    NzIconDirective,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-navbar.html',
})
export class AppleNavbarComponent extends NavbarComponent {
  protected override readonly homeUrl = '/ui-new';
}
