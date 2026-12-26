import { HttpClient, httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatTableModule } from '@angular/material/table';
import { Reservation, RESERVATION_STATUS, ReservationStatus } from '../core/models';
import { submitter } from '../core/submit';
import { LoadError } from '../ui/load-error';

@Component({
  selector: 'app-reservations',
  imports: [MatButton, MatButtonToggleModule, MatTableModule, LoadError],
  template: `
    <h1 tabindex="-1">Reservations</h1>
    <div class="bar">
      <mat-button-toggle-group
        aria-label="Which reservations"
        [value]="filter()"
        (change)="filter.set($event.value)"
      >
        <mat-button-toggle value="PENDING">To decide ({{ count('PENDING') }})</mat-button-toggle>
        <mat-button-toggle value="CONFIRMED">Confirmed</mat-button-toggle>
        <mat-button-toggle value="ALL">All</mat-button-toggle>
      </mat-button-toggle-group>
    </div>
    @if (all.error(); as error) {
      <app-load-error title="Could not load reservations" [error]="error" (retry)="all.reload()" />
    }
    @if (send.problem()) {
      <p class="problem-text" role="alert">{{ send.problem() }}</p>
    }
    <div class="scroll card" tabindex="0" role="region" aria-label="Reservation list">
      <table mat-table [dataSource]="shown()">
        <ng-container matColumnDef="student">
          <th mat-header-cell *matHeaderCellDef>Student</th>
          <td mat-cell *matCellDef="let row">
            {{ row.student }}<br /><span class="muted">{{ row.email }}</span>
          </td>
        </ng-container>
        <ng-container matColumnDef="room">
          <th mat-header-cell *matHeaderCellDef>Room</th>
          <td mat-cell *matCellDef="let row">
            {{ row.room }}, {{ row.block }}<br /><span class="muted">{{ row.residence }}</span>
          </td>
        </ng-container>
        <ng-container matColumnDef="status">
          <th mat-header-cell *matHeaderCellDef>Status</th>
          <td mat-cell *matCellDef="let row">
            <span class="tag" [class.warn]="row.status === 'PENDING'">{{ label(row) }}</span>
          </td>
        </ng-container>
        <ng-container matColumnDef="actions">
          <th mat-header-cell *matHeaderCellDef><span class="visually-hidden">Actions</span></th>
          <td mat-cell *matCellDef="let row">
            @if (row.status === 'PENDING') {
              <button matButton="filled" type="button" (click)="act(row, 'confirm')">
                Confirm <span class="visually-hidden">{{ row.student }}</span>
              </button>
              <button matButton type="button" (click)="act(row, 'reject')">
                Reject <span class="visually-hidden">{{ row.student }}</span>
              </button>
            } @else if (row.status === 'CONFIRMED') {
              <button matButton type="button" (click)="act(row, 'cancel')">
                Cancel <span class="visually-hidden">{{ row.student }}</span>
              </button>
            }
          </td>
        </ng-container>
        <tr mat-header-row *matHeaderRowDef="columns"></tr>
        <tr mat-row *matRowDef="let row; columns: columns"></tr>
        <tr class="mat-row" *matNoDataRow>
          <td class="mat-cell" [attr.colspan]="columns.length">Nothing here.</td>
        </tr>
      </table>
    </div>
  `,
  styles: `
    .scroll {
      overflow-x: auto;
      padding: 8px;
    }
    table {
      width: 100%;
      background: transparent;
    }
    td {
      padding-block: 8px;
    }
  `,
})
export class Reservations {
  private readonly http = inject(HttpClient);
  protected readonly columns = ['student', 'room', 'status', 'actions'];
  protected readonly all = httpResource<Reservation[]>(() => '/api/reservations');
  protected readonly filter = signal<ReservationStatus | 'ALL'>('PENDING');
  protected readonly shown = computed(() => {
    const list = this.all.hasValue() ? this.all.value() : [];
    return this.filter() === 'ALL' ? list : list.filter((item) => item.status === this.filter());
  });
  protected readonly send = submitter();

  protected count(status: ReservationStatus): number {
    return this.all.hasValue() ? this.all.value().filter((item) => item.status === status).length : 0;
  }

  protected label(row: Reservation): string {
    return RESERVATION_STATUS[row.status];
  }

  protected async act(row: Reservation, action: 'confirm' | 'reject' | 'cancel'): Promise<void> {
    await this.send.run(this.http.post(`/api/reservations/${row.id}/${action}`, null));
    this.all.reload();
  }
}
