import { Component, input } from '@angular/core';

/** Skeleton placeholder rows for content that is loading. */
@Component({
  selector: 'app-loading-state',
  standalone: true,
  template: `
    <div class="space-y-3">
      @for (row of rows(); track $index) {
        <div class="h-4 w-full animate-pulse rounded bg-slate-100"></div>
      }
    </div>
  `,
})
export class LoadingState {
  readonly count = input<number>(4);

  protected rows(): number[] {
    return Array.from({ length: this.count() });
  }
}
