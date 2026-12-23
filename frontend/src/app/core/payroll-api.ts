import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Employee, EmployeeData, LegalValues, NewEntry, PayRun, PayRunSummary } from './models';

@Injectable({ providedIn: 'root' })
export class PayrollApi {
  private readonly http = inject(HttpClient);

  payRuns() {
    return this.http.get<PayRunSummary[]>('/api/pay-runs');
  }

  payRun(id: number) {
    return this.http.get<PayRun>(`/api/pay-runs/${id}`);
  }

  openMonth(month: string) {
    return this.http.post<PayRunSummary>('/api/pay-runs', { month });
  }

  addEntry(payRunId: number, entry: NewEntry) {
    return this.http.post<PayRun>(`/api/pay-runs/${payRunId}/entries`, entry);
  }

  removeEntry(payRunId: number, entryId: number) {
    return this.http.delete<PayRun>(`/api/pay-runs/${payRunId}/entries/${entryId}`);
  }

  closeMonth(payRunId: number) {
    return this.http.post<PayRun>(`/api/pay-runs/${payRunId}/close`, null);
  }

  employees() {
    return this.http.get<Employee[]>('/api/employees');
  }

  saveEmployee(id: number | null, data: EmployeeData) {
    return id === null
      ? this.http.post<Employee>('/api/employees', data)
      : this.http.put<Employee>(`/api/employees/${id}`, data);
  }

  legalValues() {
    return this.http.get<LegalValues[]>('/api/legal-values');
  }
}
