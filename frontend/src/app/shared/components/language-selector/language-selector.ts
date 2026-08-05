import { Component, OnInit, inject, signal } from '@angular/core';
import { LucideAngularModule, Languages } from 'lucide-angular';
import { ReferenceService, type Language } from '../../../core/reference/reference.service';
import {
  TranslationService,
  SUPPORTED_LANGUAGES,
  type AppLanguage,
} from '../../../core/i18n/translation.service';

/**
 * Language switcher. Sources the list from the backend reference API to prove the
 * typed end-to-end path, and falls back to the built-in list if the API is down.
 */
@Component({
  selector: 'app-language-selector',
  standalone: true,
  imports: [LucideAngularModule],
  template: `
    <div class="flex items-center gap-1">
      <lucide-icon [img]="Languages" [size]="18" class="text-slate-400"></lucide-icon>
      @for (lang of languages(); track lang.code) {
        <button
          type="button"
          (click)="select(lang.code)"
          class="rounded-md px-2.5 py-1 text-sm transition-colors"
          [class.bg-brand-500]="i18n.currentLang() === lang.code"
          [class.text-white]="i18n.currentLang() === lang.code"
          [class.text-slate-600]="i18n.currentLang() !== lang.code"
          [class.hover:bg-slate-100]="i18n.currentLang() !== lang.code">
          {{ lang.nativeLabel }}
        </button>
      }
    </div>
  `,
})
export class LanguageSelector implements OnInit {
  protected readonly i18n = inject(TranslationService);
  private readonly reference = inject(ReferenceService);
  protected readonly Languages = Languages;

  protected readonly languages = signal<Language[]>(
    SUPPORTED_LANGUAGES.map((l) => ({ code: l.code, label: l.label, nativeLabel: l.label })),
  );

  ngOnInit(): void {
    this.reference.languages().subscribe({
      next: (langs) => {
        if (langs?.length) {
          this.languages.set(langs);
        }
      },
      error: () => {
        // Keep the built-in fallback list; error toast handled by the interceptor.
      },
    });
  }

  select(code: string): void {
    void this.i18n.use(code as AppLanguage);
  }
}
