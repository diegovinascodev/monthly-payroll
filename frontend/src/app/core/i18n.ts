import { HttpErrorResponse } from '@angular/common/http';
import { computed, DOCUMENT, effect, inject, Injectable, signal } from '@angular/core';
import { Language, TEXTS } from './texts';

const STORAGE_KEY = 'language';

/** Texts, dates and money in the language the person chose. */
@Injectable({ providedIn: 'root' })
export class I18n {
  private readonly document = inject(DOCUMENT);
  readonly language = signal<Language>(this.firstLanguage());
  readonly t = computed(() => TEXTS[this.language()]);

  private readonly locale = computed(() => (this.language() === 'es' ? 'es-CO' : 'en-US'));
  private readonly numbers = computed(() => new Intl.NumberFormat(this.locale(), { maximumFractionDigits: 2 }));
  private readonly days = computed(() => this.dates({ day: 'numeric', month: 'short' }));
  private readonly fullDays = computed(() => this.dates({ day: 'numeric', month: 'long', year: 'numeric' }));
  private readonly months = computed(() => this.dates({ month: 'long', year: 'numeric' }));

  constructor() {
    effect(() => {
      this.document.documentElement.lang = this.language();
      this.document.title = this.t().brand;
    });
  }

  toggle() {
    this.language.update((current) => (current === 'es' ? 'en' : 'es'));
    localStorage.setItem(STORAGE_KEY, this.language());
  }

  number(value: number) {
    return this.numbers().format(value);
  }

  money(value: number) {
    return (this.language() === 'es' ? '$\u00a0' : '$') + this.number(value);
  }

  day(isoDay: string) {
    return this.days().format(new Date(`${isoDay}T00:00:00Z`));
  }

  fullDay(isoDay: string) {
    return this.fullDays().format(new Date(`${isoDay}T00:00:00Z`));
  }

  month(isoMonth: string) {
    return this.months().format(new Date(`${isoMonth}-01T00:00:00Z`));
  }

  /** Spanish writes months in lower case, except at the start. */
  monthTitle(isoMonth: string) {
    const name = this.month(isoMonth);
    return name.charAt(0).toUpperCase() + name.slice(1);
  }

  problem(error: unknown) {
    const problems = this.t().problems;
    if (!(error instanceof HttpErrorResponse)) return problems['UNKNOWN'];
    return problems[error.error?.code] ?? (error.status === 400 ? problems['INVALID'] : problems['UNKNOWN']);
  }

  /** The API sends plain days. Reading them as UTC keeps the 1st from turning into the 31st. */
  private dates(options: Intl.DateTimeFormatOptions) {
    return new Intl.DateTimeFormat(this.locale(), { ...options, timeZone: 'UTC' });
  }

  private firstLanguage(): Language {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (saved === 'es' || saved === 'en') return saved;
    return navigator.language.startsWith('es') ? 'es' : 'en';
  }
}
