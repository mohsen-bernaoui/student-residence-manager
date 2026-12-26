import { HttpClient, httpResource } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { University } from '../core/models';
import { submitter } from '../core/submit';
import { EditForm, Field } from '../ui/edit-form';
import { LoadError } from '../ui/load-error';

@Component({
  selector: 'app-universities',
  imports: [MatButton, EditForm, LoadError],
  template: `
    <div class="bar">
      <h1 tabindex="-1">Universities</h1>
      <button matButton="filled" class="end" type="button" (click)="open({})">Add university</button>
    </div>
    @if (list.error(); as error) {
      <app-load-error title="Could not load universities" [error]="error" (retry)="list.reload()" />
    }
    @if (send.problem()) {
      <p class="problem-text" role="alert">{{ send.problem() }}</p>
    }
    @if (editing(); as current) {
      <section class="card" aria-label="University details">
        <app-edit-form
          [fields]="fields"
          [value]="current"
          [busy]="send.busy()"
          (save)="save(current.id, $event)"
          (dismiss)="editing.set(null)"
        />
      </section>
    }
    <ul class="grid">
      @for (item of list.hasValue() ? list.value() : []; track item.id) {
        <li class="card">
          <h2>{{ item.name }}</h2>
          <p class="muted">{{ item.city }}</p>
          <button matButton="outlined" type="button" (click)="open(item)">
            Edit <span class="visually-hidden">{{ item.name }}</span>
          </button>
          <button matButton type="button" (click)="remove(item)">
            Delete <span class="visually-hidden">{{ item.name }}</span>
          </button>
        </li>
      }
    </ul>
  `,
  styles: `
    .bar h1 {
      margin: 0;
    }
    section {
      margin-bottom: 16px;
    }
  `,
})
export class Universities {
  private readonly http = inject(HttpClient);
  protected readonly fields: Field[] = [
    { key: 'name', label: 'Name', type: 'text' },
    { key: 'city', label: 'City', type: 'text', max: 60 },
  ];
  protected readonly list = httpResource<University[]>(() => '/api/universities');
  protected readonly editing = signal<Partial<University> | null>(null);
  protected readonly send = submitter();

  protected open(item: Partial<University>): void {
    this.send.problem.set('');
    this.editing.set(item);
  }

  protected async save(id: number | undefined, value: Record<string, unknown>): Promise<void> {
    const request = id
      ? this.http.put(`/api/universities/${id}`, value)
      : this.http.post('/api/universities', value);
    if ((await this.send.run(request)) !== undefined) {
      this.editing.set(null);
      this.list.reload();
    }
  }

  protected async remove(item: University): Promise<void> {
    if (!confirm(`Delete ${item.name}? Its residence stays, without a university.`)) {
      return;
    }
    await this.send.run(this.http.delete(`/api/universities/${item.id}`));
    this.list.reload();
  }
}
