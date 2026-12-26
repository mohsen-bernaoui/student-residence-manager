import { Component, computed, input, output } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';

export interface Field {
  key: string;
  label: string;
  type: 'text' | 'number' | 'select';
  options?: { value: unknown; label: string }[];
  /** For numbers the allowed range; for text the longest allowed. */
  min?: number;
  max?: number;
  optional?: boolean;
}

/** The one small form behind every admin add and edit. */
@Component({
  selector: 'app-edit-form',
  imports: [ReactiveFormsModule, MatButton, MatFormFieldModule, MatInput, MatSelectModule],
  template: `
    <form [formGroup]="form()" (submit)="submit($event)">
      @for (field of fields(); track field.key) {
        <mat-form-field>
          <mat-label>{{ field.label }}</mat-label>
          @if (field.type === 'select') {
            <mat-select [formControlName]="field.key">
              @for (option of field.options; track option.value) {
                <mat-option [value]="option.value">{{ option.label }}</mat-option>
              }
            </mat-select>
          } @else {
            <input matInput [type]="field.type" [formControlName]="field.key" />
          }
          <mat-error>{{ hint(field) }}</mat-error>
        </mat-form-field>
      }
      <button matButton="filled" type="submit" [disabled]="busy()">{{ action() }}</button>
      <button matButton type="button" (click)="dismiss.emit()">Close</button>
    </form>
  `,
  styles: `
    form {
      display: flex;
      flex-wrap: wrap;
      gap: 0 12px;
      align-items: center;
      padding-top: 8px;
    }
    mat-form-field {
      flex: 1 1 160px;
    }
    button {
      margin-bottom: 22px;
    }
  `,
})
export class EditForm {
  readonly fields = input.required<Field[]>();
  readonly value = input<object>({});
  readonly action = input('Save');
  readonly busy = input(false);
  readonly save = output<Record<string, unknown>>();
  readonly dismiss = output<void>();

  protected readonly form = computed(() => {
    const current = this.value() as Record<string, unknown>;
    const controls = this.fields().map((field) => {
      const rules = field.optional ? [] : [Validators.required];
      if (field.type === 'number') {
        rules.push(Validators.min(field.min ?? 1), Validators.max(field.max ?? 10_000));
      } else if (field.type === 'text') {
        rules.push(Validators.pattern(/[\s\S]*\S[\s\S]*/), Validators.maxLength(field.max ?? 100));
      }
      return [field.key, new FormControl(current[field.key] ?? null, rules)] as const;
    });
    return new FormGroup(Object.fromEntries(controls));
  });

  protected hint(field: Field): string {
    if (field.type === 'number') {
      return `From ${field.min ?? 1} to ${field.max ?? 10_000}.`;
    }
    return `${field.label} is needed.`;
  }

  protected submit(event: Event): void {
    event.preventDefault();
    const form = this.form();
    if (form.invalid) {
      form.markAllAsTouched();
      return;
    }
    this.save.emit(form.getRawValue());
  }
}
