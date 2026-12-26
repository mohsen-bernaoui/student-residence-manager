import { HttpClient, httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { CleaningTask } from '../core/models';
import { submitter } from '../core/submit';
import { LoadError } from '../ui/load-error';

@Component({
  selector: 'app-cleaning',
  imports: [DatePipe, MatButton, LoadError],
  template: `
    <h1 tabindex="-1">Cleaning</h1>
    <p class="muted">Rooms are due three days after they were last cleaned.</p>
    @if (tasks.error(); as error) {
      <app-load-error title="Could not load the list" [error]="error" (retry)="tasks.reload()" />
    }
    @if (send.problem()) {
      <p class="problem-text" role="alert">{{ send.problem() }}</p>
    }
    <ul class="grid">
      @for (task of tasks.hasValue() ? tasks.value() : []; track task.roomId) {
        <li class="card">
          <h2>Room {{ task.number }}</h2>
          <p>{{ task.block }}, {{ task.residence }}</p>
          <p class="muted">Due since {{ task.dueOn | date: 'mediumDate' }}</p>
          <button matButton="outlined" type="button" (click)="done(task)">
            Mark as cleaned <span class="visually-hidden">room {{ task.number }}</span>
          </button>
        </li>
      } @empty {
        @if (tasks.hasValue()) {
          <li class="card"><p>Every room is up to date.</p></li>
        }
      }
    </ul>
  `,
})
export class Cleaning {
  private readonly http = inject(HttpClient);
  protected readonly tasks = httpResource<CleaningTask[]>(() => '/api/cleaning');
  protected readonly send = submitter();

  protected async done(task: CleaningTask): Promise<void> {
    await this.send.run(this.http.post(`/api/rooms/${task.roomId}/cleaned`, null));
    this.tasks.reload();
  }
}
