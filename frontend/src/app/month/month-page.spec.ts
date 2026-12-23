import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { I18n } from '../core/i18n';
import { PayRun } from '../core/models';
import { MonthPage } from './month-page';

const run: PayRun = {
  id: 1, month: '2026-07', status: 'OPEN', closedOn: null, earnings: 2_336_250, deductions: 186_900, netPay: 2_149_350,
  payslips: [{
    employeeId: 9, fullName: 'Test Person', position: 'Analyst', monthlySalary: 2_310_000, workedDays: 30,
    earnings: 2_336_250, deductions: 186_900, netPay: 2_149_350,
    lines: [
      { concept: 'SALARY', day: null, quantity: 30, base: null, percent: null, amount: 2_310_000 },
      { concept: 'DAY_OVERTIME', day: '2026-07-01', quantity: 2, base: 10_500, percent: 125, amount: 26_250 },
      { concept: 'HEALTH', day: null, quantity: null, base: 2_336_250, percent: 4, amount: 93_450 },
      { concept: 'PENSION', day: null, quantity: null, base: 2_336_250, percent: 4, amount: 93_450 },
    ],
    entries: [{ id: 5, type: 'DAY_OVERTIME', day: '2026-07-01', quantity: 2 }],
  }],
};

describe('MonthPage', () => {
  let page: HTMLElement;
  let http: HttpTestingController;
  let harness: RouterTestingHarness;

  const text = () => page.textContent!.replace(/\s+/g, ' ');
  const button = (label: string) =>
    [...page.querySelectorAll('button')].find((b) => b.textContent!.trim() === label) as HTMLButtonElement;
  const settle = () => harness.fixture.whenStable();

  beforeEach(async () => {
    localStorage.setItem('language', 'en');
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'month/:id', component: MonthPage }], withComponentInputBinding()),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create('/month/1');
    http.expectOne('/api/pay-runs').flush([{ id: 1, month: '2026-07', status: 'OPEN', closedOn: null }]);
    http.expectOne('/api/pay-runs/1').flush(run);
    await settle();
    page = harness.fixture.nativeElement;
  });

  afterEach(() => http.verify());

  it('shows the day the hours were worked, without moving it to another time zone', () => {
    expect(text()).toContain('Jul 1, 2 h of $10,500 at 125%');
    expect(text()).toContain('−93,450');
  });

  it('changes texts and number format with the language', async () => {
    TestBed.inject(I18n).toggle();
    await settle();

    expect(text()).toContain('Hora extra diurna');
    expect(text()).toContain('2.149.350');
  });

  it('asks before closing, and hides the form once the month is closed', async () => {
    button('Close month').click();
    await settle();
    http.expectNone('/api/pay-runs/1/close');

    button('Yes, close it').click();
    http.expectOne('/api/pay-runs/1/close').flush({ ...run, status: 'CLOSED', closedOn: '2026-07-31' });
    http.expectOne('/api/pay-runs').flush([]);
    await settle();

    expect(text()).toContain('Closed on July 31, 2026');
    expect(page.querySelector('form')).toBeNull();
    expect(button('Remove')).toBeUndefined();
  });

  it('explains why the server refused something', async () => {
    button('Remove').click();
    http.expectOne('/api/pay-runs/1/entries/5')
      .flush({ code: 'MONTH_IS_CLOSED' }, { status: 409, statusText: 'Conflict' });
    await settle();

    expect(page.querySelector('[role=alert]')!.textContent).toContain('already closed');
  });
});
