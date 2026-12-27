import { HttpClient, httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { Reservation, RESERVATION_STATUS } from '../core/models';
import { submitter } from '../core/submit';
import { LoadError } from '../ui/load-error';
import { RepairsPanel } from '../ui/repairs-panel';

@Component({
  selector: 'app-mine',
  imports: [DatePipe, RouterLink, MatButton, LoadError, RepairsPanel],
  template: `
    <h1 tabindex="-1">My reservation</h1>
    @if (mine.error(); as error) {
      <app-load-error title="Could not load your reservation" [error]="error" (retry)="mine.reload()" />
    }
    @if (send.problem()) {
      <p class="problem-text" role="alert">{{ send.problem() }}</p>
    }
    <ul class="stack rows">
      @for (item of mine.hasValue() ? mine.value() : []; track item.id) {
        <li class="card">
          <p>
            <span class="tag" [class.warn]="item.status === 'PENDING'">{{
              status[item.status]
            }}</span>
          </p>
          <h2>Room {{ item.room }}, {{ item.block }}</h2>
          <p class="muted">
            {{ item.residence }} · {{ item.academicYear }} · requested
            {{ item.createdAt | date: 'mediumDate' }}
          </p>
          @if (item.status === 'PENDING' || item.status === 'CONFIRMED') {
            <button matButton="outlined" type="button" [disabled]="send.busy()" (click)="cancel(item)">
              Cancel reservation
            </button>
          }
        </li>
      } @empty {
        @if (mine.hasValue()) {
          <li class="card">
            <h2>No reservation yet</h2>
            <p><a routerLink="/">Pick a residence</a> and choose a room with a free bed.</p>
          </li>
        }
      }
    </ul>
    @if (resident()) {
      <app-repairs-panel />
    }
  `,
  styles: `
    .rows {
      list-style: none;
      padding: 0;
      max-width: 640px;
    }
  `,
})
export class Mine {
  private readonly http = inject(HttpClient);
  protected readonly status = RESERVATION_STATUS;
  protected readonly mine = httpResource<Reservation[]>(() => '/api/reservations/mine');
  protected readonly send = submitter();
  protected readonly resident = computed(
    () => this.mine.hasValue() && this.mine.value().some((item) => item.status === 'CONFIRMED'),
  );

  protected async cancel(item: Reservation): Promise<void> {
    if (!confirm(`Cancel your reservation for room ${item.room}?`)) {
      return;
    }
    await this.send.run(this.http.post(`/api/reservations/${item.id}/cancel`, null));
    this.mine.reload();
  }
}
