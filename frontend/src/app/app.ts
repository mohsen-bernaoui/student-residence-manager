import { afterNextRender, Component, inject, Injector } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, skip } from 'rxjs';
import { Auth } from './core/auth';
import { Theme } from './core/theme';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MatButton],
  template: `
    <a class="skip-link" href="#main" (click)="skipToContent($event)">Skip to content</a>
    <header class="top">
      <a class="brand" routerLink="/">
        <img src="favicon.svg" alt="" width="28" height="28" />
        Dorma
      </a>
      <nav aria-label="Main">
        <a
          matButton
          routerLink="/"
          routerLinkActive="current"
          ariaCurrentWhenActive="page"
          [routerLinkActiveOptions]="{ exact: true }"
          >Residences</a
        >
        @if (auth.isAdmin()) {
          @for (link of adminLinks; track link.path) {
            <a
              matButton
              [routerLink]="link.path"
              routerLinkActive="current"
              ariaCurrentWhenActive="page"
              >{{ link.label }}</a
            >
          }
        } @else if (auth.user()) {
          <a
            matButton
            routerLink="/my-reservation"
            routerLinkActive="current"
            ariaCurrentWhenActive="page"
            >My reservation</a
          >
        }
      </nav>
      <div class="who">
        <button matButton type="button" (click)="theme.toggle()">
          {{ theme.dark() ? 'Light theme' : 'Dark theme' }}
        </button>
        @if (auth.user(); as user) {
          <span>{{ user.name }}</span>
          <button matButton="outlined" type="button" (click)="signOut()">Sign out</button>
        } @else {
          <a matButton routerLink="/register">Join</a>
          <a matButton="filled" routerLink="/sign-in">Sign in</a>
        }
      </div>
    </header>
    <main id="main" class="page" tabindex="-1">
      <router-outlet />
    </main>
  `,
})
export class App {
  protected readonly auth = inject(Auth);
  protected readonly theme = inject(Theme);
  private readonly router = inject(Router);
  protected readonly adminLinks = [
    { path: '/reservations', label: 'Reservations' },
    { path: '/universities', label: 'Universities' },
    { path: '/repairs', label: 'Repairs' },
    { path: '/cleaning', label: 'Cleaning' },
  ];

  constructor() {
    const injector = inject(Injector);
    // After moving to another page, put keyboard and screen-reader users at its heading.
    this.router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd),
        skip(1),
        takeUntilDestroyed(),
      )
      .subscribe(() =>
        afterNextRender(() => document.querySelector<HTMLElement>('main h1')?.focus(), {
          injector,
        }),
      );
  }

  protected signOut(): void {
    this.auth.signOut();
    void this.router.navigate(['/']);
  }

  protected skipToContent(event: Event): void {
    event.preventDefault();
    document.getElementById('main')?.focus();
  }
}
