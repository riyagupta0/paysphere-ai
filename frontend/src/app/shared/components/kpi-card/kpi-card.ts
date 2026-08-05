import { Component, input } from '@angular/core';
import { LucideAngularModule, type LucideIconData } from 'lucide-angular';

/**
 * Reusable dashboard KPI tile. Values are always passed in from real data — this
 * component renders a loading skeleton until `value` is provided (never fakes data).
 */
@Component({
  selector: 'app-kpi-card',
  standalone: true,
  imports: [LucideAngularModule],
  template: `
    <div class="rounded-xl border border-slate-200 bg-white p-5">
      <div class="flex items-start justify-between">
        <span class="text-sm font-medium text-slate-500">{{ label() }}</span>
        @if (icon()) {
          <span class="inline-flex h-8 w-8 items-center justify-center rounded-lg bg-brand-50 text-brand-600">
            <lucide-icon [img]="icon()!" [size]="16"></lucide-icon>
          </span>
        }
      </div>
      @if (loading()) {
        <div class="mt-3 h-8 w-24 animate-pulse rounded bg-slate-100"></div>
      } @else {
        <div class="mt-2 text-2xl font-semibold text-slate-900">{{ value() }}</div>
        @if (hint()) {
          <div class="mt-1 text-xs text-slate-400">{{ hint() }}</div>
        }
      }
    </div>
  `,
})
export class KpiCard {
  readonly label = input.required<string>();
  readonly value = input<string | number>('');
  readonly hint = input<string>('');
  readonly icon = input<LucideIconData>();
  readonly loading = input<boolean>(false);
}
