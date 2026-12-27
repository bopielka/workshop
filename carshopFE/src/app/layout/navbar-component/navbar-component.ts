import { Component, inject, signal, ChangeDetectionStrategy } from '@angular/core';
import { NzMenuDirective, NzMenuDividerDirective, NzMenuItemComponent } from 'ng-zorro-antd/menu';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { Router, RouterLink } from '@angular/router';
import { NgOptimizedImage } from '@angular/common';
import { NzHeaderComponent } from 'ng-zorro-antd/layout';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzMessageService } from 'ng-zorro-antd/message';
import { NzTooltipDirective } from 'ng-zorro-antd/tooltip';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzDrawerComponent, NzDrawerContentDirective } from 'ng-zorro-antd/drawer';
import { AuthService } from '@/app/shared/services/auth.service';
import { Role } from '@/app/domain/enums/Role';

@Component({
  selector: 'app-navbar-component',
  imports: [
    NzMenuDirective,
    NzMenuItemComponent,
    NzMenuDividerDirective,
    TranslatePipe,
    RouterLink,
    NgOptimizedImage,
    NzHeaderComponent,
    NzFlexDirective,
    NzIconDirective,
    NzTooltipDirective,
    NzButtonComponent,
    NzDrawerComponent,
    NzDrawerContentDirective,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './navbar-component.html',
})
export class NavbarComponent {
  protected readonly homeUrl: string = '/home';
  protected menuOpen = signal(false);

  protected authService = inject(AuthService);
  protected translate = inject(TranslateService);
  private router = inject(Router);
  private message = inject(NzMessageService);

  protected get otherLang(): string {
    return this.translate.currentLang() === 'pl' ? 'English' : 'Polski';
  }

  protected get langTooltip(): string {
    return this.translate.currentLang() === 'pl' ? 'Zmień język' : 'Switch language';
  }

  protected toggleLang(): void {
    this.translate.use(this.translate.currentLang() === 'pl' ? 'en' : 'pl');
  }

  protected isManager(): boolean {
    return this.authService.hasRole(Role.MANAGE_CARS);
  }

  protected isLoggedIn(): boolean {
    return this.authService.isLoggedIn();
  }

  protected async logout(): Promise<void> {
    try {
      await this.authService.logout();
    } catch {
      this.message.error(this.translate.instant('logout_error'));
      return;
    }
    await this.router.navigate([this.homeUrl]);
  }
}
