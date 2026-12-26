import { HttpClient } from '@angular/common/http';
import { Component, inject, input, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Router, RouterLink } from '@angular/router';
import { Auth } from '../core/auth';
import { Session } from '../core/models';
import { submitter } from '../core/submit';

/** Accounts that exist only when the API runs with its demo profile. */
const DEMO: Record<string, string> = {
  student: 'student@residence.local',
  admin: 'admin@residence.local',
};

@Component({
  selector: 'app-sign-in',
  imports: [ReactiveFormsModule, RouterLink, MatButton, MatFormFieldModule, MatInput],
  template: `
    <form class="card narrow" [formGroup]="form" (submit)="signIn($event)">
      <h1 tabindex="-1">Sign in</h1>
      <mat-form-field class="field-full">
        <mat-label>Email</mat-label>
        <input matInput type="email" autocomplete="username" formControlName="email" />
        <mat-error>Enter your email address.</mat-error>
      </mat-form-field>
      <mat-form-field class="field-full">
        <mat-label>Password</mat-label>
        <input matInput type="password" autocomplete="current-password" formControlName="password" />
        <mat-error>Enter your password.</mat-error>
      </mat-form-field>
      @if (send.problem()) {
        <p class="problem-text" role="alert">{{ send.problem() }}</p>
      }
      <button matButton="filled" type="submit" [disabled]="send.busy()">Sign in</button>
      <p>New here? <a routerLink="/register">Create a student account</a>.</p>
    </form>
  `,
  styles: `
    .narrow {
      display: block;
      max-width: 420px;
      margin: 0 auto;
    }
    button {
      margin-bottom: 16px;
    }
  `,
})
export class SignIn implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly auth = inject(Auth);

  readonly back = input<string>();
  readonly demo = input<string>();

  protected readonly form = new FormGroup({
    email: new FormControl('', { nonNullable: true, validators: Validators.required }),
    password: new FormControl('', { nonNullable: true, validators: Validators.required }),
  });
  protected readonly send = submitter();

  ngOnInit(): void {
    const email = DEMO[this.demo() ?? ''];
    if (email) {
      this.form.setValue({ email, password: 'Demo-pass-2026' });
    }
  }

  protected async signIn(event: Event): Promise<void> {
    event.preventDefault();
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const session = await this.send.run(
      this.http.post<Session>('/api/auth/login', this.form.getRawValue()),
    );
    if (session) {
      this.auth.start(session);
      // Only paths inside this app: a link cannot send someone elsewhere after signing in.
      const back = this.back();
      await this.router.navigateByUrl(back?.startsWith('/') && !back.startsWith('//') ? back : '/');
    }
  }
}
