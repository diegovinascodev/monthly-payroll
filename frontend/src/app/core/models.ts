export type Status = 'OPEN' | 'CLOSED';

export const ENTRY_TYPES = [
  'DAY_OVERTIME',
  'NIGHT_OVERTIME',
  'SUNDAY_DAY_OVERTIME',
  'SUNDAY_NIGHT_OVERTIME',
  'NIGHT_SURCHARGE',
  'UNPAID_LEAVE',
] as const;
export type EntryType = (typeof ENTRY_TYPES)[number];

export type Concept =
  | Exclude<EntryType, 'UNPAID_LEAVE'>
  | 'SALARY'
  | 'TRANSPORT_ALLOWANCE'
  | 'HEALTH'
  | 'PENSION'
  | 'SOLIDARITY_FUND';

export interface PayRunSummary {
  id: number;
  month: string;
  status: Status;
  closedOn: string | null;
}

export interface PayslipLine {
  concept: Concept;
  day: string | null;
  quantity: number | null;
  base: number | null;
  percent: number | null;
  amount: number;
}

export interface WorkEntry {
  id: number;
  type: EntryType;
  day: string;
  quantity: number;
}

export interface Payslip {
  employeeId: number;
  fullName: string;
  position: string;
  monthlySalary: number;
  workedDays: number;
  lines: PayslipLine[];
  earnings: number;
  deductions: number;
  netPay: number;
  entries: WorkEntry[];
}

export interface PayRun extends PayRunSummary {
  earnings: number;
  deductions: number;
  netPay: number;
  payslips: Payslip[];
}

export interface NewEntry {
  employeeId: number;
  type: EntryType;
  day: string;
  quantity: number;
}

export interface EmployeeData {
  fullName: string;
  position: string;
  monthlySalary: number;
  hiredOn: string;
}

export interface Employee extends EmployeeData {
  id: number;
}

export interface LegalValues {
  validFrom: string;
  minimumWage: number;
  transportAllowance: number;
  monthlyHours: number;
  sundaySurcharge: number;
  reasonEn: string;
  reasonEs: string;
}

const DEDUCTIONS: readonly Concept[] = ['HEALTH', 'PENSION', 'SOLIDARITY_FUND'];
export const isDeduction = (concept: Concept) => DEDUCTIONS.includes(concept);
