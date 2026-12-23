import { Component, computed, inject, signal } from '@angular/core';
import { I18n } from '../core/i18n';
import { LegalValues } from '../core/models';
import { PayrollApi } from '../core/payroll-api';

const EXAMPLE_SALARY = 2_310_000;

@Component({
  selector: 'app-legal-values-page',
  template: `
    @let t = i18n.t();
    <div class="page-head"><div><h1>{{ t.lawTitle }}</h1><p class="lead">{{ t.lawLead }}</p></div></div>
    @if (problem()) { <p class="problem" role="alert">{{ problem() }}</p> }
    @if (rows().length) {
      <section class="panel scroll">
        <table>
          <thead>
            <tr>
              <th>{{ t.validFrom }}</th><th class="num">{{ t.sundaySurcharge }}</th><th class="num">{{ t.monthlyHours }}</th>
              <th class="num">{{ t.minimumWage }}</th><th class="num">{{ t.transportAllowance }}</th><th>{{ t.reason }}</th>
            </tr>
          </thead>
          <tbody>
            @for (row of rows(); track row.validFrom) {
              <tr>
                <td><b>{{ i18n.fullDay(row.validFrom) }}</b></td>
                <td class="num"><span [class.changed]="row.sundayChanged">{{ row.sundaySurcharge }}%</span></td>
                <td class="num"><span [class.changed]="row.hoursChanged">{{ row.monthlyHours }}</span></td>
                <td class="num">{{ i18n.number(row.minimumWage) }}</td>
                <td class="num">{{ i18n.number(row.transportAllowance) }}</td>
                <td>{{ i18n.language() === 'es' ? row.reasonEs : row.reasonEn }}</td>
              </tr>
            }
          </tbody>
        </table>
      </section>
      <section class="example">
        <h2>{{ t.exampleTitle }}</h2>
        <p class="lead">{{ t.exampleLead }} {{ t.exampleSalary }}: {{ i18n.money(salary) }}.</p>
        <ul>
          @for (row of rows(); track row.validFrom) {
            <li class="panel">
              <h3>{{ i18n.fullDay(row.validFrom) }}</h3>
              <dl>
                <div><dt>{{ t.exampleDay }}</dt><dd>{{ i18n.money(row.weekdayHour) }}</dd></div>
                <div><dt>{{ t.exampleSunday }}</dt><dd>{{ i18n.money(row.sundayHour) }}</dd></div>
              </dl>
            </li>
          }
        </ul>
      </section>
    }
  `,
  styles: `
    .changed { padding: 2px 8px; border-radius: 4px; background: var(--amber); font-weight: 700; }
    td:first-child { white-space: nowrap; }
    td:last-child { min-width: 24ch; }
    .example { margin-top: 40px; }
    .example ul { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; margin-top: 16px; }
    li { padding: 16px 18px; }
    dl { margin-top: 8px; }
    dl div { display: flex; justify-content: space-between; gap: 12px; padding: 4px 0; }
    dd { font-family: var(--mono); }
    @media (max-width: 860px) { .example ul { grid-template-columns: minmax(0, 1fr); } }
  `,
})
export class LegalValuesPage {
  protected readonly i18n = inject(I18n);
  protected readonly salary = EXAMPLE_SALARY;
  private readonly values = signal<LegalValues[]>([]);
  private readonly error = signal<unknown>(null);
  protected readonly problem = computed(() => (this.error() ? this.i18n.problem(this.error()) : null));

  protected readonly rows = computed(() =>
    this.values().map((row, i, all) => {
      const before = all[i - 1];
      const hour = (percent: number) => Math.round((EXAMPLE_SALARY * percent) / (row.monthlyHours * 100));
      return {
        ...row,
        sundayChanged: !!before && before.sundaySurcharge !== row.sundaySurcharge,
        hoursChanged: !!before && before.monthlyHours !== row.monthlyHours,
        weekdayHour: hour(125),
        sundayHour: hour(125 + row.sundaySurcharge),
      };
    }),
  );

  constructor() {
    inject(PayrollApi).legalValues().subscribe({ next: (v) => this.values.set(v), error: (e) => this.error.set(e) });
  }
}
