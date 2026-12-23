import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { I18n } from './core/i18n';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <header class="bar">
      <a class="brand" routerLink="/month">{{ i18n.t().brand }}</a>
      <nav>
        <a routerLink="/month" routerLinkActive="on" ariaCurrentWhenActive="page">{{ i18n.t().navMonth }}</a>
        <a routerLink="/employees" routerLinkActive="on" ariaCurrentWhenActive="page">{{ i18n.t().navEmployees }}</a>
        <a routerLink="/legal-values" routerLinkActive="on" ariaCurrentWhenActive="page">{{ i18n.t().navLaw }}</a>
      </nav>
      <button type="button" (click)="i18n.toggle()">{{ i18n.t().otherLanguage }}</button>
    </header>
    <main class="page"><router-outlet /></main>
    <footer>{{ i18n.t().demo }}</footer>
  `,
  styles: `
    .bar { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 28px; padding: 10px max(3vw, 16px); background: var(--ground); color: var(--light); }
    .brand { margin-right: auto; font-weight: 700; font-stretch: 108%; }
    a { padding: 10px 0; color: inherit; text-decoration: none; }
    nav { display: flex; gap: 24px; }
    nav a { border-bottom: 3px solid transparent; }
    nav a:hover { text-decoration: underline; }
    nav a.on { border-color: var(--amber); }
    button { min-height: 44px; padding: 0 14px; border: 1.5px solid var(--mist); border-radius: 6px; background: none; font-weight: 600; cursor: pointer; }
    button:hover { background: var(--field); }
    footer { padding: 20px 16px 32px; text-align: center; font-size: 14px; color: var(--soft); }
    @media (max-width: 640px) { nav { order: 3; width: 100%; } }
  `,
})
export class App {
  protected readonly i18n = inject(I18n);
}
