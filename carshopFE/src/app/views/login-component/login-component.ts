import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzCardComponent } from 'ng-zorro-antd/card';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import {
  NzFormControlComponent,
  NzFormDirective,
  NzFormItemComponent,
  NzFormLabelComponent,
} from 'ng-zorro-antd/form';
import { NzRowDirective } from 'ng-zorro-antd/grid';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import {
  NzInputDirective,
  NzInputPasswordDirective,
  NzInputPrefixDirective,
  NzInputWrapperComponent,
} from 'ng-zorro-antd/input';
import { AuthService } from '@/app/shared/services/auth.service';

/** The texts for a wrong username or password, and for too many of them. */
const FAILED: Record<number, string> = { 401: 'login_failed', 429: 'login_blocked' };

@Component({
  selector: 'app-login-component',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    NzAlertComponent,
    NzButtonComponent,
    NzCardComponent,
    NzFlexDirective,
    NzFormDirective,
    NzFormItemComponent,
    NzFormLabelComponent,
    NzFormControlComponent,
    // its selector includes nz-form-item: gives it the flex row layout (ant-row)
    NzRowDirective,
    NzIconDirective,
    NzInputDirective,
    NzInputWrapperComponent,
    NzInputPasswordDirective,
    NzInputPrefixDirective,
  ],
  templateUrl: './login-component.html',
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  protected form = inject(NonNullableFormBuilder).group({
    username: ['', Validators.required],
    password: ['', Validators.required],
  });
  protected pending = signal(false);
  /** Translation key of the error shown above the form. */
  protected error = signal<string | null>(null);

  constructor() {
    if (this.auth.isLoggedIn()) void this.router.navigateByUrl(this.target());
  }

  protected async submit(): Promise<void> {
    if (this.form.invalid || this.pending()) return;
    this.pending.set(true);
    this.error.set(null);
    const { username, password } = this.form.getRawValue();
    try {
      await this.auth.login(username, password);
      await this.router.navigateByUrl(this.target());
    } catch (e) {
      const status = e instanceof HttpErrorResponse ? e.status : 0;
      this.error.set(FAILED[status] ?? 'login_error');
      this.form.controls.password.reset();
    } finally {
      this.pending.set(false);
    }
  }

  // a getter: read already in the constructor, before a subclass sets its fields
  protected get defaultTarget(): string {
    return '/manage-cars';
  }

  /** Where to go after the login: the page that asked for it, only paths inside the app. */
  private target(): string {
    const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
    return returnUrl?.startsWith('/') && !returnUrl.startsWith('//')
      ? returnUrl
      : this.defaultTarget;
  }
}
