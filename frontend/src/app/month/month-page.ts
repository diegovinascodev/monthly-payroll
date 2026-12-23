import { Component, computed, effect, inject, input, numberAttribute, signal, untracked, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { finalize, Observable } from 'rxjs';
import { I18n } from '../core/i18n';
import { NewEntry, PayRun, PayRunSummary } from '../core/models';
import { PayrollApi } from '../core/payroll-api';
import { EntriesForm } from './entries-form';
import { PayslipCard } from './payslip-card';

@Component({
  selector: 'app-month-page',
  imports: [EntriesForm, PayslipCard],
  templateUrl: './month-page.html',
  styleUrl: './month-page.css',
})
export class MonthPage {
  private readonly api = inject(PayrollApi);
  private readonly router = inject(Router);
  protected readonly i18n = inject(I18n);

  /** From the address: /month/3. Without it, the latest month is shown. */
  readonly id = input(NaN, { transform: numberAttribute });

  protected readonly months = signal<PayRunSummary[] | null>(null);
  protected readonly run = signal<PayRun | null>(null);
  protected readonly busy = signal(false);
  protected readonly askingToClose = signal(false);
  private readonly error = signal<unknown>(null);
  private readonly selectedId = signal<number | null>(null);
  private readonly entriesForm = viewChild(EntriesForm);

  protected readonly problem = computed(() => (this.error() ? this.i18n.problem(this.error()) : null));
  protected readonly selected = computed(() => {
    const payslips = this.run()?.payslips ?? [];
    return payslips.find((p) => p.employeeId === this.selectedId()) ?? payslips[0] ?? null;
  });
  protected readonly nextMonth = computed(() => {
    const latest = this.months()?.[0]?.month;
    if (!latest) return new Date().toISOString().slice(0, 7);
    const [year, month] = latest.split('-').map(Number);
    return new Date(Date.UTC(year, month, 1)).toISOString().slice(0, 7);
  });

  constructor() {
    this.loadMonths();
    effect(() => {
      const id = this.id();
      untracked(() => this.load(id));
    });
  }

  protected goTo(id: number | string) {
    this.router.navigate(['/month', id]);
  }

  protected select(employeeId: number) {
    this.selectedId.set(employeeId);
    this.error.set(null);
  }

  protected openNextMonth() {
    this.send(this.api.openMonth(this.nextMonth()), (month) => {
      this.loadMonths();
      this.goTo(month.id);
    });
  }

  protected addEntry(entry: NewEntry) {
    this.send(this.api.addEntry(this.run()!.id, entry), (run) => {
      this.run.set(run);
      this.entriesForm()?.clear();
    });
  }

  protected removeEntry(entryId: number) {
    this.send(this.api.removeEntry(this.run()!.id, entryId), (run) => this.run.set(run));
  }

  protected closeMonth() {
    this.send(this.api.closeMonth(this.run()!.id), (run) => {
      this.run.set(run);
      this.askingToClose.set(false);
      this.loadMonths();
    });
  }

  private loadMonths() {
    this.api.payRuns().subscribe({
      next: (months) => {
        this.months.set(months);
        if (Number.isNaN(this.id()) && months.length) {
          this.router.navigate(['/month', months[0].id], { replaceUrl: true });
        }
      },
      error: (e) => this.error.set(e),
    });
  }

  private load(id: number) {
    this.askingToClose.set(false);
    if (!Number.isNaN(id)) this.send(this.api.payRun(id), (run) => this.run.set(run));
  }

  private send<T>(request: Observable<T>, done: (answer: T) => void) {
    this.busy.set(true);
    this.error.set(null);
    request.pipe(finalize(() => this.busy.set(false))).subscribe({ next: done, error: (e) => this.error.set(e) });
  }
}
