import { DOCUMENT } from '@angular/common';
import { Injectable, inject, signal } from '@angular/core';
import { dictionaries } from './translations';

type Language = 'es' | 'en';

@Injectable({ providedIn: 'root' })
export class TranslationService {
  private readonly document = inject(DOCUMENT);
  private readonly preferenceKey = 'agdi.language';
  readonly current = signal<Language>(this.initialLanguage());

  constructor() {
    this.document.documentElement.lang = this.current();
  }

  select(language: Language): void {
    this.current.set(language);
    this.document.documentElement.lang = language;
    localStorage.setItem(this.preferenceKey, language);
  }

  text(source: unknown, ...parameters: unknown[]): string {
    const value = String(source ?? '');
    const message = dictionaries[this.current()].get(value) ?? value;
    return parameters.length
      ? message.replace(/\{(\d+)\}/g, (_, index: string) => String(parameters[Number(index)] ?? ''))
      : message;
  }

  locale(): string {
    return this.current() === 'en' ? 'en-US' : 'es-CR';
  }

  formatAmount(amount: number, currency: string): string {
    return new Intl.NumberFormat(this.locale(), { style: 'currency', currency }).format(amount);
  }

  private initialLanguage(): Language {
    const saved = localStorage.getItem(this.preferenceKey);
    if (saved === 'en' || saved === 'es') return saved;
    return navigator.language.toLowerCase().startsWith('en') ? 'en' : 'es';
  }
}
