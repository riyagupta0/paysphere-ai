import { Directive, TemplateRef, ViewContainerRef, effect, inject, input } from '@angular/core';
import { AuthService } from './auth.service';

/**
 * Structural directive that renders content only if the current user has the given
 * permission(s). UX convenience only — the backend still enforces authorization.
 *
 * Usage: <button *appHasPermission="'REFUND_APPROVE'">Approve</button>
 */
@Directive({
  selector: '[appHasPermission]',
  standalone: true,
})
export class HasPermissionDirective {
  private readonly auth = inject(AuthService);
  private readonly templateRef = inject(TemplateRef<unknown>);
  private readonly viewContainer = inject(ViewContainerRef);

  readonly appHasPermission = input.required<string | string[]>();

  private visible = false;

  constructor() {
    effect(() => {
      // Re-evaluate when the user (and thus permissions) changes.
      this.auth.user();
      const required = this.appHasPermission();
      const allowed = Array.isArray(required)
        ? this.auth.hasAnyPermission(required)
        : this.auth.hasPermission(required);

      if (allowed && !this.visible) {
        this.viewContainer.createEmbeddedView(this.templateRef);
        this.visible = true;
      } else if (!allowed && this.visible) {
        this.viewContainer.clear();
        this.visible = false;
      }
    });
  }
}
