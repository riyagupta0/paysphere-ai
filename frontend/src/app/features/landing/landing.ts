import { Component, inject, signal, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { LucideAngularModule, ShieldCheck, Bot, Languages, Boxes } from 'lucide-angular';

import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService, AppLanguage } from '../../core/i18n/translation.service';
import { HealthService } from '../../core/health/health.service';

type BackendState = 'checking' | 'online' | 'offline';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [ButtonModule, LucideAngularModule, TranslatePipe, RouterLink],
  templateUrl: './landing.html',
})
export class Landing implements OnInit {
  protected readonly i18n = inject(TranslationService);
  private readonly health = inject(HealthService);

  // Icons exposed to the template.
  protected readonly icons = { ShieldCheck, Bot, Languages, Boxes };

  protected readonly backend = signal<BackendState>('checking');

  ngOnInit(): void {
    this.health.ping().subscribe({
      next: () => this.backend.set('online'),
      error: () => this.backend.set('offline'),
    });
  }

  switchLanguage(lang: AppLanguage): void {
    void this.i18n.use(lang);
  }
}
