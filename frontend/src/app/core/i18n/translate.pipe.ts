import { Pipe, PipeTransform, inject } from '@angular/core';
import { TranslationService } from './translation.service';

/**
 * Usage: {{ 'common.appName' | t }}
 *
 * Impure so it recomputes when the active language changes. For hot loops prefer
 * binding to the service signal directly, but for UI labels this is idiomatic.
 */
@Pipe({ name: 't', standalone: true, pure: false })
export class TranslatePipe implements PipeTransform {
  private readonly i18n = inject(TranslationService);

  transform(key: string): string {
    // Touch the signal so the pipe is re-evaluated on language change.
    this.i18n.currentLang();
    return this.i18n.translate(key);
  }
}
