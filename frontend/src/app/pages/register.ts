import { HttpClient, httpResource } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Router, RouterLink } from '@angular/router';
import { Auth } from '../core/auth';
import { Session } from '../core/models';
import { submitter } from '../core/submit';

const required = () =>
  new FormControl('', { nonNullable: true, validators: Validators.required });

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink, MatButton, MatFormFieldModule, MatInput],
  template: `
    <form class="card narrow" [formGroup]="form" (submit)="register($event)">
      <h1 tabindex="-1">Create a student account</h1>
      <mat-form-field class="field-full">
        <mat-label>First name</mat-label>
        <input matInput autocomplete="given-name" formControlName="firstName" />
        <mat-error>Enter your first name.</mat-error>
      </mat-form-field>
      <mat-form-field class="field-full">
        <mat-label>Last name</mat-label>
        <input matInput autocomplete="family-name" formControlName="lastName" />
        <mat-error>Enter your last name.</mat-error>
      </mat-form-field>
      <mat-form-field class="field-full">
        <mat-label>Email</mat-label>
        <input matInput type="email" autocomplete="email" formControlName="email" />
        <mat-error>Enter a valid email address.</mat-error>
      </mat-form-field>
      <mat-form-field class="field-full">
        <mat-label>Password</mat-label>
        <input matInput type="password" autocomplete="new-password" formControlName="password" />
        <mat-hint>At least 8 characters.</mat-hint>
        <mat-error>Use at least 8 characters.</mat-error>
      </mat-form-field>

      <div class="captcha">
        @if (challenge.hasValue()) {
          <img [src]="challenge.value().image" width="200" height="64" alt="Five letters and digits to copy" />
        }
        <button matButton type="button" (click)="challenge.reload()">New picture</button>
      </div>
      <mat-form-field class="field-full">
        <mat-label>Characters in the picture</mat-label>
        <input matInput autocomplete="off" autocapitalize="characters" formControlName="captcha" />
        <mat-error>Copy the characters from the picture.</mat-error>
      </mat-form-field>

      @if (send.problem()) {
        <p class="problem-text" role="alert">{{ send.problem() }}</p>
      }
      <button matButton="filled" type="submit" [disabled]="send.busy()">Create account</button>
      <p>Already have one? <a routerLink="/sign-in">Sign in</a>.</p>
    </form>
  `,
  styles: `
    .narrow {
      display: block;
      max-width: 420px;
      margin: 0 auto;
    }
    mat-form-field {
      margin-bottom: 8px;
    }
    .captcha {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 12px;
      margin: 8px 0 12px;
    }
    img {
      border-radius: 8px;
      border: 1px solid var(--mat-sys-outline-variant);
    }
  `,
})
export class Register {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly auth = inject(Auth);

  protected readonly challenge = httpResource<{ id: string; image: string }>(
    () => '/api/auth/captcha',
  );
  protected readonly form = new FormGroup({
    firstName: required(),
    lastName: required(),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email],
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(8)],
    }),
    captcha: required(),
  });
  protected readonly send = submitter();

  protected async register(event: Event): Promise<void> {
    event.preventDefault();
    if (this.form.invalid || !this.challenge.hasValue()) {
      this.form.markAllAsTouched();
      return;
    }
    const body = { ...this.form.getRawValue(), captchaId: this.challenge.value().id };
    const session = await this.send.run(this.http.post<Session>('/api/auth/register', body));
    if (session) {
      this.auth.start(session);
      await this.router.navigate(['/']);
    } else {
      // Each picture works once, right or wrong.
      this.form.controls.captcha.reset();
      this.challenge.reload();
    }
  }
}
