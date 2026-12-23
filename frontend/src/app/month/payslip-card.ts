import { Component, computed, inject, input } from '@angular/core';
import { I18n } from '../core/i18n';
import { isDeduction, Payslip, PayslipLine } from '../core/models';

/** The payslip as the person receives it: one line per concept and a net pay that adds up. */
@Component({
  selector: 'app-payslip-card',
  template: `
    @let t = i18n.t();
    <header>
      <h2>{{ payslip().fullName }}</h2>
      <p>{{ payslip().position }}. {{ t.salaryOf }}: {{ i18n.money(payslip().monthlySalary) }}</p>
    </header>
    <ul>
      @for (line of lines(); track $index) {
        <li>
          <span>{{ line.name }}<small>{{ line.detail }}</small></span>
          <span class="amount">{{ line.amount }}</span>
        </li>
      }
    </ul>
    <p class="net"><span>{{ t.netPay }}</span><span class="amount">{{ i18n.money(payslip().netPay) }}</span></p>
  `,
  styles: `
    :host { display: block; overflow: hidden; background: var(--paper); border: 1px solid var(--rule); border-radius: 8px; }
    header { padding: 18px 20px 14px; }
    header p { color: var(--soft); }
    li, .net { display: flex; align-items: baseline; justify-content: space-between; gap: 16px; padding: 9px 20px; }
    li:nth-child(odd) { background: var(--bar); }
    .amount { font-family: var(--mono); white-space: nowrap; }
    .net { padding-block: 14px; background: var(--amber); font-weight: 700; font-size: 18px; }
  `,
})
export class PayslipCard {
  protected readonly i18n = inject(I18n);
  readonly payslip = input.required<Payslip>();

  protected readonly lines = computed(() =>
    this.payslip().lines.map((line) => ({
      name: this.i18n.t().concepts[line.concept],
      detail: this.detail(line),
      amount: (isDeduction(line.concept) ? '−' : '') + this.i18n.number(line.amount),
    })),
  );

  private detail(line: PayslipLine) {
    const t = this.i18n.t();
    if (line.day) {
      const hours = this.i18n.number(line.quantity!);
      return `${this.i18n.day(line.day)}, ${t.hoursDetail(hours, this.i18n.money(line.base!), line.percent!)}`;
    }
    return line.percent !== null ? t.percentDetail(line.percent, this.i18n.money(line.base!)) : `${line.quantity} ${t.daysUnit}`;
  }
}
