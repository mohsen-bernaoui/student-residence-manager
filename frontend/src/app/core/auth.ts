import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { Session } from './models';

const KEY = 'residence.session';

function stored(): Session | null {
  try {
    return JSON.parse(sessionStorage.getItem(KEY) ?? 'null') as Session | null;
  } catch {
    return null;
  }
}

/** The signed-in user. The token lasts as long as the browser tab. */
@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly session = signal(stored());
  readonly user = computed(() => this.session()?.user ?? null);
  /** Only decides what the screen offers. The API checks every request itself. */
  readonly isAdmin = computed(() => this.user()?.role === 'ADMIN');

  get token(): string | undefined {
    return this.session()?.token;
  }

  start(session: Session): void {
    sessionStorage.setItem(KEY, JSON.stringify(session));
    this.session.set(session);
  }

  signOut(): void {
    sessionStorage.removeItem(KEY);
    this.session.set(null);
  }
}

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(Auth);
  const router = inject(Router);
  // Only our own API ever sees the token.
  if (!request.url.startsWith('/api/') || request.url.startsWith('/api/auth/') || !auth.token) {
    return next(request);
  }
  return next(request.clone({ setHeaders: { Authorization: `Bearer ${auth.token}` } })).pipe(
    catchError((error: unknown) => {
      // The session ran out: ask for it again instead of showing errors.
      if (error instanceof HttpErrorResponse && error.status === 401) {
        auth.signOut();
        void router.navigate(['/sign-in'], { queryParams: { back: router.url } });
      }
      return throwError(() => error);
    }),
  );
};

export const signedInOnly: CanActivateFn = (_route, state) =>
  inject(Auth).user()
    ? true
    : inject(Router).createUrlTree(['/sign-in'], { queryParams: { back: state.url } });

export const adminOnly: CanActivateFn = (route, state) => {
  const auth = inject(Auth);
  if (auth.user() && !auth.isAdmin()) {
    return inject(Router).createUrlTree(['/']);
  }
  return signedInOnly(route, state);
};
