import { Injectable, inject, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';

export type AppLanguage = 'en' | 'hi';

/** Languages selectable at launch (PRD I18N-001/002). Architecture allows more. */
export const SUPPORTED_LANGUAGES: { code: AppLanguage; label: string }[] = [
  { code: 'en', label: 'English' },
  { code: 'hi', label: 'हिन्दी' },
];

const STORAGE_KEY = 'paysphere.lang';

/**
 * Lightweight JSON-based i18n (per master prompt: "clean JSON translation
 * architecture"). Dictionaries live in /i18n/{lang}.json and are loaded at
 * startup and on language switch. No user-facing string is hard-coded.
 */
@Injectable({ providedIn: 'root' })
export class TranslationService {
  private readonly http = inject(HttpClient);

  private readonly dictionary = signal<Record<string, unknown>>({});
  readonly currentLang = signal<AppLanguage>('en');
  readonly languages = SUPPORTED_LANGUAGES;

  /** Reactive flag so components can re-render on dictionary changes. */
  readonly ready = computed(() => Object.keys(this.dictionary()).length > 0);

  /** Called by an app initializer before first render. */
  async init(): Promise<void> {
    const saved = (localStorage.getItem(STORAGE_KEY) as AppLanguage | null) ?? 'en';
    await this.use(saved);
  }

  async use(lang: AppLanguage): Promise<void> {
    const dict = await firstValueFrom(
      this.http.get<Record<string, unknown>>(`/i18n/${lang}.json`),
    );
    this.dictionary.set(dict);
    this.currentLang.set(lang);
    localStorage.setItem(STORAGE_KEY, lang);
    document.documentElement.lang = lang;
  }

  /** Resolve a dot-path key, falling back to the key itself if missing. */
  translate(key: string): string {
    const value = key
      .split('.')
      .reduce<unknown>((acc, part) => (acc && typeof acc === 'object'
        ? (acc as Record<string, unknown>)[part]
        : undefined), this.dictionary());
    return typeof value === 'string' ? value : key;
  }
}
