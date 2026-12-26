import { HttpClient, httpResource } from '@angular/common/http';
import { Component, computed, inject, input, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatProgressBar } from '@angular/material/progress-bar';
import { Router, RouterLink } from '@angular/router';
import { Auth } from '../core/auth';
import { lastValue } from '../core/last-value';
import { Block, ResidenceDetail, Room, ROOM_TYPE, University } from '../core/models';
import { submitter } from '../core/submit';
import { Beds } from '../ui/beds';
import { EditForm, Field } from '../ui/edit-form';
import { LoadError } from '../ui/load-error';

/** Which admin form is open. Only one at a time. */
interface Editing {
  title: string;
  fields: Field[];
  value: object;
  method: 'POST' | 'PUT';
  url: string;
}

const ROOM_FIELDS: Field[] = [
  { key: 'number', label: 'Room number', type: 'number', max: 9999 },
  {
    key: 'type',
    label: 'Type',
    type: 'select',
    options: Object.entries(ROOM_TYPE).map(([value, label]) => ({ value, label })),
  },
];
const BLOCK_FIELDS: Field[] = [
  { key: 'name', label: 'Block name', type: 'text', max: 60 },
  { key: 'capacity', label: 'Capacity in beds', type: 'number', max: 2000 },
];

@Component({
  selector: 'app-residence',
  imports: [RouterLink, MatButton, MatProgressBar, Beds, EditForm, LoadError],
  templateUrl: './residence.html',
  styleUrl: './residence.scss',
})
export class ResidencePage {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  protected readonly auth = inject(Auth);
  protected readonly typeName = ROOM_TYPE;

  readonly id = input.required<string>();

  protected readonly resource = httpResource<ResidenceDetail>(
    () => `/api/residences/${this.id()}`,
  );
  protected readonly detail = lastValue<ResidenceDetail>(this.resource, () => this.id());
  private readonly universities = httpResource<University[]>(() =>
    this.auth.isAdmin() ? '/api/universities' : undefined,
  );
  protected readonly editing = signal<Editing | null>(null);
  /** The room a student is being asked to confirm. */
  protected readonly choosing = signal<Room | null>(null);
  protected readonly send = submitter();

  private readonly residenceFields = computed<Field[]>(() => [
    { key: 'name', label: 'Name', type: 'text' },
    { key: 'capacity', label: 'Capacity in beds', type: 'number' },
    {
      key: 'universityId',
      label: 'University',
      type: 'select',
      optional: true,
      options: [
        { value: null, label: 'None' },
        ...(this.universities.hasValue() ? this.universities.value() : []).map((item) => ({
          value: item.id,
          label: item.name,
        })),
      ],
    },
  ]);

  protected editResidence(detail: ResidenceDetail): void {
    this.open({
      title: 'Edit residence',
      fields: this.residenceFields(),
      value: detail.residence,
      method: 'PUT',
      url: `/api/residences/${detail.residence.id}`,
    });
  }

  protected addBlock(): void {
    this.open({
      title: 'New block',
      fields: BLOCK_FIELDS,
      value: {},
      method: 'POST',
      url: `/api/residences/${this.id()}/blocks`,
    });
  }

  protected editBlock(block: Block): void {
    this.open({
      title: `Edit ${block.name}`,
      fields: BLOCK_FIELDS,
      value: block,
      method: 'PUT',
      url: `/api/blocks/${block.id}`,
    });
  }

  protected addRoom(block: Block): void {
    this.open({
      title: `New room in ${block.name}`,
      fields: ROOM_FIELDS,
      value: {},
      method: 'POST',
      url: `/api/blocks/${block.id}/rooms`,
    });
  }

  protected editRoom(room: Room): void {
    this.open({
      title: `Edit room ${room.number}`,
      fields: ROOM_FIELDS,
      value: room,
      method: 'PUT',
      url: `/api/rooms/${room.id}`,
    });
  }

  private open(editing: Editing): void {
    this.send.problem.set('');
    this.editing.set(editing);
  }

  protected async save(editing: Editing, value: Record<string, unknown>): Promise<void> {
    const request = this.http.request(editing.method, editing.url, { body: value });
    if ((await this.send.run(request)) !== undefined) {
      this.editing.set(null);
      this.resource.reload();
    }
  }

  protected async remove(url: string, what: string): Promise<void> {
    if (!confirm(`Delete ${what}?`)) {
      return;
    }
    await this.send.run(this.http.delete(url));
    this.resource.reload();
  }

  protected async removeResidence(name: string): Promise<void> {
    if (!confirm(`Delete ${name}?`)) {
      return;
    }
    if ((await this.send.run(this.http.delete(`/api/residences/${this.id()}`))) !== undefined) {
      await this.router.navigate(['/']);
    }
  }

  protected choose(room: Room): void {
    this.send.problem.set('');
    if (!this.auth.user()) {
      void this.router.navigate(['/sign-in'], { queryParams: { back: this.router.url } });
      return;
    }
    this.choosing.set(room);
  }

  protected async reserve(room: Room): Promise<void> {
    const done = await this.send.run(this.http.post('/api/reservations', { roomId: room.id }));
    this.choosing.set(null);
    if (done) {
      await this.router.navigate(['/my-reservation']);
    } else {
      this.resource.reload();
    }
  }
}
