import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet, Router, NavigationEnd } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map, startWith } from 'rxjs';
import {
  LucideAngularModule,
  LayoutDashboard,
  ShoppingCart,
  Wallet,
  Boxes,
  Truck,
  Store,
  Bot,
  BarChart3,
  ScrollText,
  Building2,
  Package,
  FileText,
  ClipboardList,
  Menu,
  PanelLeftClose,
  LogOut,
  type LucideIconData,
} from 'lucide-angular';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { LanguageSelector } from '../../../shared/components/language-selector/language-selector';
import { AuthService } from '../../auth/auth.service';

interface NavItem {
  labelKey: string;
  icon: LucideIconData;
  route: string;
  enabled: boolean;
}

/**
 * Authenticated application shell: fixed sidebar (collapsible on desktop, drawer on
 * mobile), top bar with breadcrumbs + language selector, and the routed content area.
 * Nav items for unbuilt modules are disabled and marked "soon" until their phase lands.
 */
@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, LucideAngularModule, TranslatePipe, LanguageSelector],
  templateUrl: './shell.html',
})
export class Shell {
  private readonly router = inject(Router);
  protected readonly auth = inject(AuthService);

  protected readonly icons = { Menu, PanelLeftClose, LogOut };
  protected readonly collapsed = signal(false);
  protected readonly mobileOpen = signal(false);

  logout(): void {
    this.auth.logout();
    void this.router.navigate(['/login']);
  }

  switchOrg(event: Event): void {
    const orgId = (event.target as HTMLSelectElement).value;
    if (!orgId || orgId === this.auth.user()?.organizationId) {
      return;
    }
    this.auth.switchOrganization(orgId).subscribe({
      // Reload so all tenant-scoped views refetch under the new organization.
      next: () => window.location.reload(),
    });
  }

  protected readonly nav: NavItem[] = [
    { labelKey: 'nav.dashboard', icon: LayoutDashboard, route: '/app/dashboard', enabled: true },
    { labelKey: 'nav.organization', icon: Building2, route: '/app/organization', enabled: true },
    { labelKey: 'nav.vendors', icon: Store, route: '/app/vendors', enabled: true },
    { labelKey: 'nav.catalog', icon: Package, route: '/app/catalog', enabled: true },
    { labelKey: 'nav.procurement', icon: ShoppingCart, route: '/app/purchase-requests', enabled: true },
    { labelKey: 'nav.rfq', icon: FileText, route: '/app/rfqs', enabled: true },
    { labelKey: 'nav.orders', icon: ClipboardList, route: '/app/purchase-orders', enabled: true },
    { labelKey: 'nav.finance', icon: Wallet, route: '/app/finance', enabled: false },
    { labelKey: 'nav.inventory', icon: Boxes, route: '/app/inventory', enabled: false },
    { labelKey: 'nav.logistics', icon: Truck, route: '/app/logistics', enabled: false },
    { labelKey: 'nav.ai', icon: Bot, route: '/app/ai', enabled: false },
    { labelKey: 'nav.reports', icon: BarChart3, route: '/app/reports', enabled: false },
    { labelKey: 'nav.audit', icon: ScrollText, route: '/app/audit', enabled: false },
  ];

  /** Current top-level section, derived from the active URL, for the breadcrumb. */
  private readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map((e) => e.urlAfterRedirects),
      startWith(this.router.url),
    ),
    { initialValue: this.router.url },
  );

  protected readonly activeLabelKey = computed(() => {
    const url = this.currentUrl();
    return this.nav.find((n) => url.startsWith(n.route))?.labelKey ?? 'nav.dashboard';
  });

  toggleSidebar(): void {
    this.collapsed.update((c) => !c);
  }

  toggleMobile(): void {
    this.mobileOpen.update((o) => !o);
  }

  closeMobile(): void {
    this.mobileOpen.set(false);
  }
}
