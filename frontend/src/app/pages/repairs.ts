import { HttpClient, httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatInputModule } from '@angular/material/input';
import { Repair, REPAIR_CATEGORY, REPAIR_STATUS, RepairStatus } from '../core/models';
import { submitter } from '../core/submit';
import { LoadError } from '../ui/load-error';

@Component({
  selector: 'app-repairs',
  imports: [DatePipe, MatButton, MatButtonToggleModule, MatInputModule, LoadError],
  template: `
    <h1 tabindex="-1">Repairs</h1>
    <div class="bar">
      <mat-button-toggle-group
        aria-label="Which requests"
        [value]="filter()"
        (change)="filter.set($event.value)"
      >
        <mat-button-toggle value="OPEN">Open ({{ count('OPEN') }})</mat-button-toggle>
        <mat-button-toggle value="IN_PROGRESS"
          >In progress ({{ count('IN_PROGRESS') }})</mat-button-toggle
        >
        <mat-button-toggle value="DONE">Done</mat-button-toggle>
      </mat-button-toggle-group>
    </div>
    @if (all.error(); as error) {
      <app-load-error title="Could not load requests" [error]="error" (retry)="all.reload()" />
    }
    @if (send.problem()) {
      <p class="problem-text" role="alert">{{ send.problem() }}</p>
    }
    <ul class="stack">
      @for (item of shown(); track item.id) {
        <li class="card">
          <h2>{{ label[item.category] }}, room {{ item.room }}</h2>
          <p class="muted">
            {{ item.block }}, {{ item.residence }} · {{ item.student }} ·
            {{ item.createdAt | date: 'MMM d, HH:mm' }}
          </p>
          <p class="words">{{ item.description }}</p>
          @if (item.status === 'DONE') {
            @if (item.staffNote) {
              <p class="words muted">Note: {{ item.staffNote }}</p>
            }
          } @else {
            <div class="actions">
              <mat-form-field subscriptSizing="dynamic">
                <mat-label>Note to the resident (optional)</mat-label>
                <input matInput maxlength="300" #note />
              </mat-form-field>
              @if (item.status === 'OPEN') {
                <button matButton="outlined" type="button" (click)="start(item)">
                  Start work
                  <span class="visually-hidden">in room {{ item.room }}</span>
                </button>
              }
              <button matButton="filled" type="button" (click)="finish(item, note.value)">
                Mark done <span class="visually-hidden">in room {{ item.room }}</span>
              </button>
            </div>
          }
        </li>
      } @empty {
        @if (all.hasValue()) {
          <li class="card">Nothing here.</li>
        }
      }
    </ul>
  `,
  styles: `
    ul {
      list-style: none;
      padding: 0;
      max-width: 760px;
    }
    h2 {
      margin-top: 0;
    }
    .words {
      overflow-wrap: anywhere;
    }
    .actions {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 8px 12px;
    }
    mat-form-field {
      flex: 1 1 260px;
    }
  `,
})
export class Repairs {
  private readonly http = inject(HttpClient);
  protected readonly label = REPAIR_CATEGORY;
  protected readonly all = httpResource<Repair[]>(() => '/api/repairs');
  protected readonly filter = signal<RepairStatus>('OPEN');
  protected readonly shown = computed(() =>
    this.all.hasValue() ? this.all.value().filter((item) => item.status === this.filter()) : [],
  );
  protected readonly send = submitter();

  protected count(status: RepairStatus): number {
    return this.all.hasValue() ? this.all.value().filter((item) => item.status === status).length : 0;
  }

  protected async start(item: Repair): Promise<void> {
    await this.send.run(this.http.post(`/api/repairs/${item.id}/start`, null));
    this.all.reload();
  }

  protected async finish(item: Repair, note: string): Promise<void> {
    await this.send.run(this.http.post(`/api/repairs/${item.id}/finish`, { note }));
    this.all.reload();
  }
}
