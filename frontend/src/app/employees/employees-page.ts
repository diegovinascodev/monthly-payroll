import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { I18n } from '../core/i18n';
import { Employee } from '../core/models';
import { PayrollApi } from '../core/payroll-api';

@Component({
  selector: 'app-employees-page',
  imports: [ReactiveFormsModule],
  template: `
    @let t = i18n.t();
    <div class="page-head"><div><h1>{{ t.navEmployees }}</h1><p class="lead">{{ t.employeesLead }}</p></div></div>
    <div class="columns">
      <section class="panel scroll">
        <table>
          <thead><tr><th>{{ t.employee }}</th><th>{{ t.hiredOn }}</th><th class="num">{{ t.monthlySalary }}</th><th></th></tr></thead>
          <tbody>
            @for (e of employees(); track e.id) {
              <tr [class.on]="e.id === editing()">
                <td><b>{{ e.fullName }}</b><small>{{ e.position }}</small></td>
                <td>{{ i18n.fullDay(e.hiredOn) }}</td>
                <td class="num">{{ i18n.number(e.monthlySalary) }}</td>
                <td class="num"><button type="button" class="link" (click)="edit(e)" [attr.aria-label]="t.edit + ' ' + e.fullName">{{ t.edit }}</button></td>
              </tr>
            }
          </tbody>
        </table>
      </section>
      <form class="panel" [formGroup]="form" (ngSubmit)="save()">
        <h2>{{ editing() === null ? t.newEmployee : t.editEmployee }}</h2>
        <label class="field">{{ t.fullName }}<input formControlName="fullName" maxlength="120" autocomplete="off"></label>
        <label class="field">{{ t.position }}<input formControlName="position" maxlength="80" autocomplete="off"></label>
        <label class="field">{{ t.monthlySalary }}<input type="number" formControlName="monthlySalary" min="1" step="1" inputmode="numeric"></label>
        <label class="field">{{ t.hiredOn }}<input type="date" formControlName="hiredOn"></label>
        <div class="actions">
          <button class="btn" [disabled]="form.invalid">{{ t.save }}</button>
          @if (editing() !== null) { <button type="button" class="btn ghost" (click)="reset()">{{ t.cancel }}</button> }
          <span role="status">{{ saved() ? t.saved : '' }}</span>
        </div>
        @if (problem()) { <p class="problem" role="alert">{{ problem() }}</p> }
      </form>
    </div>
  `,
  styles: `
    .columns { display: grid; grid-template-columns: minmax(0, 1.8fr) minmax(0, 1fr); align-items: start; gap: 20px; }
    form { display: grid; gap: 14px; padding: 20px; }
    .actions { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; }
    tr.on { background: var(--bar); }
    @media (max-width: 900px) { .columns { grid-template-columns: minmax(0, 1fr); } }
    @media (max-width: 560px) { th, td { padding-inline: 8px; } }
  `,
})
export class EmployeesPage {
  private readonly api = inject(PayrollApi);
  protected readonly i18n = inject(I18n);
  protected readonly employees = signal<Employee[]>([]);
  protected readonly editing = signal<number | null>(null);
  protected readonly saved = signal(false);
  private readonly error = signal<unknown>(null);
  protected readonly problem = computed(() => (this.error() ? this.i18n.problem(this.error()) : null));

  protected readonly form = new FormGroup({
    fullName: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/)] }),
    position: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/)] }),
    monthlySalary: new FormControl<number | null>(null, [Validators.required, Validators.min(1), Validators.pattern(/^\d{1,10}$/)]),
    hiredOn: new FormControl('', { nonNullable: true, validators: Validators.required }),
  });

  constructor() {
    this.load();
  }

  protected edit(employee: Employee) {
    const { id, ...data } = employee;
    this.reset();
    this.editing.set(id);
    this.form.setValue(data);
  }

  protected reset() {
    this.editing.set(null);
    this.saved.set(false);
    this.error.set(null);
    this.form.reset();
  }

  protected save() {
    const { monthlySalary, ...rest } = this.form.getRawValue();
    if (this.form.invalid || monthlySalary === null) return;
    this.api.saveEmployee(this.editing(), { ...rest, monthlySalary }).subscribe({
      next: () => {
        this.reset();
        this.saved.set(true);
        this.load();
      },
      error: (e) => this.error.set(e),
    });
  }

  private load() {
    this.api.employees().subscribe({ next: (list) => this.employees.set(list), error: (e) => this.error.set(e) });
  }
}
