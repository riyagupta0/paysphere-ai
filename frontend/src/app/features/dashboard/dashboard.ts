import { Component } from '@angular/core';
import {
  IndianRupee,
  FileText,
  ShoppingCart,
  CheckCircle2,
  type LucideIconData,
} from 'lucide-angular';
import { KpiCard } from '../../shared/components/kpi-card/kpi-card';
import { EmptyState } from '../../shared/components/empty-state/empty-state';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { TranslatePipe } from '../../core/i18n/translate.pipe';

interface Kpi {
  labelKey: string;
  icon: LucideIconData;
}

/**
 * Dashboard scaffold. KPI values are intentionally empty ("—") in Phase 1 — real
 * figures come from backend aggregation queries once the owning modules exist.
 * We never hard-code dashboard numbers (PRD 33 / master prompt §72).
 */
@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [KpiCard, EmptyState, PageHeader, TranslatePipe],
  templateUrl: './dashboard.html',
})
export class Dashboard {
  protected readonly kpis: Kpi[] = [
    { labelKey: 'dashboard.kpi.spend', icon: IndianRupee },
    { labelKey: 'dashboard.kpi.activeRfqs', icon: FileText },
    { labelKey: 'dashboard.kpi.purchaseOrders', icon: ShoppingCart },
    { labelKey: 'dashboard.kpi.paymentSuccess', icon: CheckCircle2 },
  ];
}
