import { Component, computed, input } from '@angular/core';

export type BadgeTone = 'neutral' | 'info' | 'success' | 'warning' | 'danger';

/** Maps common domain statuses to a tone. Extended as modules define their states. */
const STATUS_TONE: Record<string, BadgeTone> = {
  DRAFT: 'neutral',
  PENDING: 'warning',
  SUBMITTED: 'info',
  APPROVED: 'success',
  ACKNOWLEDGED: 'info',
  COMPLETED: 'success',
  CAPTURED: 'success',
  SETTLED: 'success',
  DELIVERED: 'success',
  MATCHED: 'success',
  ACTIVE: 'success',
  REJECTED: 'danger',
  CANCELLED: 'danger',
  FAILED: 'danger',
  EXCEPTION: 'danger',
  MISMATCH: 'danger',
  REFUNDED: 'info',
  PARTIALLY_REFUNDED: 'warning',
};

@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `
    <span
      class="inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-medium"
      [class]="classes()">
      <span class="h-1.5 w-1.5 rounded-full" [class]="dotClass()"></span>
      {{ label() || status() }}
    </span>
  `,
})
export class StatusBadge {
  readonly status = input.required<string>();
  readonly label = input<string>('');
  /** Optional explicit tone override. */
  readonly tone = input<BadgeTone | undefined>();

  protected readonly resolvedTone = computed<BadgeTone>(
    () => this.tone() ?? STATUS_TONE[this.status()?.toUpperCase()] ?? 'neutral',
  );

  protected readonly classes = computed(() => {
    const map: Record<BadgeTone, string> = {
      neutral: 'bg-slate-100 text-slate-700',
      info: 'bg-blue-100 text-blue-700',
      success: 'bg-emerald-100 text-emerald-700',
      warning: 'bg-amber-100 text-amber-700',
      danger: 'bg-rose-100 text-rose-700',
    };
    return map[this.resolvedTone()];
  });

  protected readonly dotClass = computed(() => {
    const map: Record<BadgeTone, string> = {
      neutral: 'bg-slate-400',
      info: 'bg-blue-500',
      success: 'bg-emerald-500',
      warning: 'bg-amber-500',
      danger: 'bg-rose-500',
    };
    return map[this.resolvedTone()];
  });
}
