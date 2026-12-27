import { HttpClient, httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormControl, FormGroup, FormGroupDirective, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Repair, REPAIR_CATEGORY, REPAIR_STATUS, RepairCategory } from '../core/models';
import { submitter } from '../core/submit';
import { LoadError } from './load-error';

/** A resident's form to report a problem in their room, and what became of earlier ones. */
@Component({
  selector: 'app-repairs-panel',
  imports: [DatePipe, ReactiveFormsModule, MatButton, MatInputModule, MatSelectModule, LoadError],
  template: `
    <section class="card" aria-labelledby="report-title">
      <h2 id="report-title">Report a problem</h2>
      <p class="muted">Staff see it with your room number and update it here.</p>
      <form [formGroup]="form" #formRef="ngForm" (ngSubmit)="report(formRef)">
        <mat-form-field class="full">
          <mat-label>What is it about?</mat-label>
          <mat-select formControlName="category">
            @for (choice of categories; track choice[0]) {
              <mat-option [value]="choice[0]">{{ choice[1] }}</mat-option>
            }
          </mat-select>
          <mat-error>Choose one.</mat-error>
        </mat-form-field>
        <mat-form-field class="full">
          <mat-label>What is wrong?</mat-label>
          <textarea matInput rows="3" maxlength="500" formControlName="description"></textarea>
          <mat-error>Describe the problem.</mat-error>
        </mat-form-field>
        @if (send.problem()) {
          <p class="problem-text" role="alert">{{ send.problem() }}</p>
        }
        <button matButton="filled" type="submit" [disabled]="send.busy()">Send request</button>
      </form>
    </section>

    @if (repairs.error(); as error) {
      <app-load-error title="Could not load your requests" [error]="error" (retry)="repairs.reload()" />
    }
    @if (repairs.hasValue() && repairs.value().length) {
      <section aria-labelledby="requests-title">
        <h2 id="requests-title">Your requests</h2>
        <ul class="stack">
          @for (item of repairs.value(); track item.id) {
            <li class="card">
              <p>
                <span class="tag" [class.warn]="item.status !== 'DONE'">{{
                  status[item.status]
                }}</span>
              </p>
              <p class="words">{{ item.description }}</p>
              <p class="muted">
                {{ label[item.category] }} · room {{ item.room }} · reported
                {{ item.createdAt | date: 'mediumDate' }}
              </p>
              @if (item.staffNote) {
                <p class="words">Staff: {{ item.staffNote }}</p>
              }
            </li>
          }
        </ul>
      </section>
    }
  `,
  styles: `
    :host {
      display: block;
      max-width: 640px;
      margin-top: 24px;
    }
    .full {
      width: 100%;
    }
    ul {
      list-style: none;
      padding: 0;
    }
    .words {
      overflow-wrap: anywhere;
    }
    section + section h2 {
      margin-top: 28px;
    }
  `,
})
export class RepairsPanel {
  private readonly http = inject(HttpClient);
  protected readonly status = REPAIR_STATUS;
  protected readonly label = REPAIR_CATEGORY;
  protected readonly categories = Object.entries(REPAIR_CATEGORY);
  protected readonly repairs = httpResource<Repair[]>(() => '/api/repairs/mine');
  protected readonly send = submitter();
  protected readonly form = new FormGroup({
    category: new FormControl<RepairCategory | null>(null, Validators.required),
    description: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/)],
    }),
  });

  protected async report(directive: FormGroupDirective): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    if (await this.send.run(this.http.post('/api/repairs', this.form.getRawValue()))) {
      directive.resetForm();
      this.repairs.reload();
    }
  }
}
