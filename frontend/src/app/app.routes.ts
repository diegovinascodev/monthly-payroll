import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: 'month', loadComponent: () => import('./month/month-page').then((m) => m.MonthPage) },
  { path: 'month/:id', loadComponent: () => import('./month/month-page').then((m) => m.MonthPage) },
  { path: 'employees', loadComponent: () => import('./employees/employees-page').then((m) => m.EmployeesPage) },
  {
    path: 'legal-values',
    loadComponent: () => import('./legal-values/legal-values-page').then((m) => m.LegalValuesPage),
  },
  { path: '**', redirectTo: 'month' },
];
