import { Component, computed, inject, input, output } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { I18n } from '../core/i18n';
import { ENTRY_TYPES, EntryType, NewEntry, Payslip } from '../core/models';

/** Records overtime, night hours and leave for one person. The rules are checked by the server. */
@Component({
  selector: 'app-entries-form',
  imports: [ReactiveFormsModule],
  template: `
    @let t = i18n.t();
    <h3>{{ t.entriesTitle }}</h3>
    <ul>
      @for (entry of payslip().entries; track entry.id) {
        <li>
          <span>
            {{ t.concepts[entry.type] }}
            <small>{{ i18n.day(entry.day) }}, {{ i18n.number(entry.quantity) }} {{ entry.type === 'UNPAID_LEAVE' ? t.daysUnit : t.hoursUnit }}</small>
          </span>
          @if (editable()) {
            <button type="button" class="link" [disabled]="busy()" (click)="removed.emit(entry.id)">{{ t.remove }}</button>
          }
        </li>
      } @empty {
        <li class="none">{{ t.noEntries }}</li>
      }
    </ul>
    @if (editable()) {
      <form [formGroup]="form" (ngSubmit)="submit()">
        <label class="field type">{{ t.type }}
          <select formControlName="type">
            @for (type of types; track type) { <option [value]="type">{{ t.concepts[type] }}</option> }
          </select>
        </label>
        <label class="field">{{ t.day }}
          <input type="date" formControlName="day" [min]="month() + '-01'" [max]="lastDay()">
        </label>
        <label class="field">{{ isLeave() ? t.leaveDays : t.hours }}
          <input type="number" formControlName="quantity" [min]="isLeave() ? 1 : 0.25" [step]="isLeave() ? 1 : 0.25" inputmode="decimal">
        </label>
        <button class="btn" [disabled]="form.invalid || busy()">{{ t.add }}</button>
      </form>
    }
  `,
  styles: `
    :host { display: block; padding: 18px 20px; background: var(--paper); border: 1px solid var(--rule); border-radius: 8px; }
    ul { margin-top: 6px; }
    li { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 8px 0; border-top: 1px solid var(--rule); }
    li:first-child { border: 0; }
    .none { color: var(--soft); }
    form { display: grid; grid-template-columns: 1.4fr 1fr auto; align-items: end; gap: 12px; margin-top: 10px; padding-top: 16px; border-top: 1px solid var(--rule); }
    .type { grid-column: 1 / -1; }
    @media (max-width: 480px) { form { grid-template-columns: 1fr 1fr; } form .btn { grid-column: 1 / -1; } }
  `,
})
export class EntriesForm {
  protected readonly i18n = inject(I18n);
  protected readonly types = ENTRY_TYPES;
  readonly payslip = input.required<Payslip>();
  readonly month = input.required<string>();
  readonly editable = input.required<boolean>();
  readonly busy = input(false);
  readonly added = output<NewEntry>();
  readonly removed = output<number>();

  protected readonly form = new FormGroup({
    type: new FormControl<EntryType>('DAY_OVERTIME', { nonNullable: true }),
    day: new FormControl('', { nonNullable: true, validators: Validators.required }),
    quantity: new FormControl<number | null>(null, [Validators.required, Validators.min(0.01)]),
  });
  private readonly type = toSignal(this.form.controls.type.valueChanges, { initialValue: 'DAY_OVERTIME' as EntryType });
  protected readonly isLeave = computed(() => this.type() === 'UNPAID_LEAVE');
  protected readonly lastDay = computed(() => {
    const [year, month] = this.month().split('-').map(Number);
    return new Date(Date.UTC(year, month, 0)).toISOString().slice(0, 10);
  });

  protected submit() {
    const { type, day, quantity } = this.form.getRawValue();
    if (this.form.invalid || quantity === null) return;
    this.added.emit({ employeeId: this.payslip().employeeId, type, day, quantity });
  }

  /** Called when the server accepted the entry, so a refused one stays on screen to be fixed. */
  clear() {
    this.form.reset({ type: this.form.controls.type.value });
  }
}
