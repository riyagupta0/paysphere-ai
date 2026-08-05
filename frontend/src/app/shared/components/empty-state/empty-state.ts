import { Component, input } from '@angular/core';
import { LucideAngularModule, Inbox, type LucideIconData } from 'lucide-angular';

/** Consistent empty state for lists/tables with no data yet. */
@Component({
  selector: 'app-empty-state',
  standalone: true,
  imports: [LucideAngularModule],
  template: `
    <div class="flex flex-col items-center justify-center rounded-xl border border-dashed border-slate-200 bg-white px-6 py-12 text-center">
      <span class="mb-3 inline-flex h-12 w-12 items-center justify-center rounded-full bg-slate-100 text-slate-400">
        <lucide-icon [img]="icon()" [size]="22"></lucide-icon>
      </span>
      <h3 class="text-sm font-semibold text-slate-700">{{ title() }}</h3>
      @if (description()) {
        <p class="mt-1 max-w-sm text-sm text-slate-500">{{ description() }}</p>
      }
    </div>
  `,
})
export class EmptyState {
  readonly title = input.required<string>();
  readonly description = input<string>('');
  readonly icon = input<LucideIconData>(Inbox);
}
