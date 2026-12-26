import { Component, computed, input } from '@angular/core';

/** One mark per bed, with the count in words for anyone who cannot see them. */
@Component({
  selector: 'app-beds',
  template: `
    <span class="marks" aria-hidden="true">
      @for (taken of marks(); track $index) {
        <span class="bed" [class.taken]="taken"></span>
      }
    </span>
    <span>{{ free() === 0 ? 'Full' : free() + ' of ' + beds() + ' free' }}</span>
  `,
  styles: `
    :host {
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .marks {
      display: inline-flex;
      gap: 3px;
    }
    .bed {
      width: 14px;
      height: 20px;
      border-radius: 4px;
      border: 2px solid var(--mat-sys-primary);
    }
    .bed.taken {
      background: var(--mat-sys-primary);
    }
  `,
})
export class Beds {
  readonly beds = input.required<number>();
  readonly free = input.required<number>();
  protected readonly marks = computed(() =>
    Array.from({ length: this.beds() }, (_, index) => index >= this.free()),
  );
}
