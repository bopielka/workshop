import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from '@/app/shared/services/auth.service';
import { Role } from '@/app/domain/enums/Role';

/** Pages for the logged-in administrator; `data.role` optionally names the required role. */
export const authGuard: CanActivateFn = (route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isLoggedIn()) {
    return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
  }
  const requiredRole = route.data['role'] as Role | undefined;
  return !requiredRole || auth.hasRole(requiredRole) ? true : router.parseUrl('/home');
};
