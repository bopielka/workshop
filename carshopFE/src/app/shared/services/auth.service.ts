import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { Role } from '@/app/domain/enums/Role';

export interface CurrentUser {
  username: string;
  roles: string[];
}

const BASE = '/api/auth';

/**
 * The administrator's login. The session lives in an HttpOnly cookie set by the backend, so the
 * frontend only keeps who is logged in. Angular's HttpClient sends the backend's XSRF-TOKEN cookie
 * back in the X-XSRF-TOKEN header on every changing request.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private user = signal<CurrentUser | null>(null);

  readonly currentUser = this.user.asReadonly();
  readonly isLoggedIn = computed(() => this.user() !== null);

  hasRole(role: Role): boolean {
    return this.user()?.roles.includes(role) ?? false;
  }

  /** Asks the backend who is logged in (204 = nobody); also gives the browser the CSRF cookie. */
  async refresh(): Promise<void> {
    this.user.set(await firstValueFrom(this.http.get<CurrentUser | null>(`${BASE}/me`)));
  }

  /** Rejects with HttpErrorResponse 401 for a wrong username or password. */
  async login(username: string, password: string): Promise<void> {
    const form = new HttpParams().set('username', username).set('password', password);
    await firstValueFrom(this.http.post<void>(`${BASE}/login`, form));
    await this.refresh();
  }

  /** Rejects when the backend did not end the session: the administrator is still logged in. */
  async logout(): Promise<void> {
    await firstValueFrom(this.http.post<void>(`${BASE}/logout`, null));
    this.user.set(null);
  }

  /** The backend no longer knows the session (it expired or the backend restarted). */
  sessionEnded(): void {
    this.user.set(null);
  }
}
