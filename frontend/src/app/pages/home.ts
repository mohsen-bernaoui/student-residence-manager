import { HttpClient, httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatProgressBar } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { Auth } from '../core/auth';
import { Residence, University } from '../core/models';
import { submitter } from '../core/submit';
import { EditForm, Field } from '../ui/edit-form';
import { LoadError } from '../ui/load-error';

@Component({
  selector: 'app-home',
  imports: [RouterLink, MatButton, MatProgressBar, EditForm, LoadError],
  template: `
    @if (!auth.user()) {
      <section class="hero">
        <h1 tabindex="-1">Your room for the university year, without the queue.</h1>
        <p class="lead">
          See which beds are free, reserve one, and follow the approval. Residence staff manage
          buildings, requests and cleaning in the same place.
        </p>
        <p class="bar">
          <a matButton="filled" routerLink="/sign-in" [queryParams]="{ demo: 'student' }"
            >Try as a student</a
          >
          <a matButton="outlined" routerLink="/sign-in" [queryParams]="{ demo: 'admin' }"
            >Try as staff</a
          >
        </p>
      </section>
      <h2>Residences</h2>
    } @else {
      <div class="bar">
        <h1 tabindex="-1">Residences</h1>
        @if (auth.isAdmin()) {
          <button matButton="filled" class="end" type="button" (click)="adding.set(true)">
            Add residence
          </button>
        }
      </div>
    }
    @if (adding()) {
      <section class="card" aria-label="New residence">
        <app-edit-form
          [fields]="fields()"
          action="Add"
          [busy]="send.busy()"
          (save)="add($event)"
          (dismiss)="adding.set(false)"
        />
        @if (send.problem()) {
          <p class="problem-text" role="alert">{{ send.problem() }}</p>
        }
      </section>
    }
    @if (residences.isLoading()) {
      <mat-progress-bar mode="indeterminate" aria-label="Loading residences" />
    }
    @if (residences.error(); as error) {
      <app-load-error
        title="Could not load residences"
        [error]="error"
        (retry)="residences.reload()"
      />
    }
    <ul class="grid">
      @for (item of residences.hasValue() ? residences.value() : []; track item.id) {
        <li class="card place">
          <h3>
            <a [routerLink]="['/residences', item.id]">{{ item.name }}</a>
          </h3>
          <p class="muted">
            {{ item.university ?? 'No university yet' }}
            @if (item.city) {
              · {{ item.city }}
            }
          </p>
          <p>
            <span class="figure">{{ item.freeBeds }}</span>
            {{ item.freeBeds === 1 ? 'bed' : 'beds' }} free of {{ item.beds }}
          </p>
        </li>
      } @empty {
        @if (residences.hasValue()) {
          <li class="card"><p>No residences yet.</p></li>
        }
      }
    </ul>
  `,
  styles: `
    .hero {
      margin-bottom: 24px;
    }
    .hero h1 {
      font-size: clamp(2.25rem, 1rem + 5vw, 3.75rem);
      line-height: 1.05;
      max-width: 18ch;
    }
    .lead {
      max-width: 56ch;
      font-size: 1.15rem;
      margin-bottom: 20px;
    }
    .bar h1 {
      margin: 0;
    }
    section.card {
      margin-bottom: 16px;
    }
    .place {
      position: relative;
    }
    .place h3 a {
      color: inherit;
      text-decoration: none;
    }
    .place h3 a::after {
      content: '';
      position: absolute;
      inset: 0;
      border-radius: 16px;
    }
    @media (hover: hover) {
      .place:hover {
        border-color: var(--mat-sys-primary);
      }
    }
  `,
})
export class Home {
  private readonly http = inject(HttpClient);
  protected readonly auth = inject(Auth);

  protected readonly residences = httpResource<Residence[]>(() => '/api/residences');
  private readonly universities = httpResource<University[]>(() =>
    this.auth.isAdmin() ? '/api/universities' : undefined,
  );
  protected readonly adding = signal(false);
  protected readonly send = submitter();

  protected readonly fields = computed<Field[]>(() => [
    { key: 'name', label: 'Name', type: 'text' },
    { key: 'capacity', label: 'Capacity in beds', type: 'number' },
    {
      key: 'universityId',
      label: 'University',
      type: 'select',
      optional: true,
      options: (this.universities.hasValue() ? this.universities.value() : []).map((item) => ({
        value: item.id,
        label: item.name,
      })),
    },
  ]);

  protected async add(value: Record<string, unknown>): Promise<void> {
    if ((await this.send.run(this.http.post('/api/residences', value))) !== undefined) {
      this.adding.set(false);
      this.residences.reload();
    }
  }
}
