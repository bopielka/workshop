import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { LoginComponent } from './login-component';

@Component({ template: '' })
class ManagePage {}

describe('LoginComponent', () => {
  it('logs the administrator in after a wrong password, never to another site', async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'login', component: LoginComponent },
          { path: 'manage-cars', component: ManagePage },
        ]),
      ],
    });
    const http = TestBed.inject(HttpTestingController);
    // a link that tries to send the administrator elsewhere after the login
    const harness = await RouterTestingHarness.create('/login?returnUrl=//evil.example');
    const page = harness.routeNativeElement!;
    const type = (id: string, value: string) => {
      const input = page.querySelector<HTMLInputElement>(`#${id}`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    };
    const submit = () => {
      harness.detectChanges();
      page.querySelector('button')!.click();
    };

    type('username', 'manager');
    type('password', 'wrong');
    submit();
    http.expectOne('/api/auth/login').flush(null, { status: 401, statusText: 'Unauthorized' });
    await vi.waitFor(() => {
      harness.detectChanges();
      expect(page.querySelector('nz-alert')).not.toBeNull();
    });
    expect(page.querySelector<HTMLInputElement>('#password')!.value).toBe('');
    expect(TestBed.inject(Router).url).toBe('/login?returnUrl=%2F%2Fevil.example');

    // too many of them
    type('password', 'wrong again');
    submit();
    http.expectOne('/api/auth/login').flush(null, { status: 429, statusText: 'Too Many Requests' });
    await vi.waitFor(() => {
      harness.detectChanges();
      expect(page.querySelector('nz-alert')?.textContent).toContain('login_blocked');
    });

    type('password', 'right');
    submit();
    const login = http.expectOne('/api/auth/login');
    expect(login.request.body.toString()).toBe('username=manager&password=right');
    login.flush(null, { status: 204, statusText: 'No Content' });
    await vi
      .waitFor(() => http.expectOne('/api/auth/me'))
      .then((me) => me.flush({ username: 'manager', roles: ['manage-cars'] }));
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/manage-cars'));
  });
});
