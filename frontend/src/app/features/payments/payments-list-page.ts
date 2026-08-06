import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { Router } from '@angular/router';
import { TableModule } from 'primeng/table';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { EmptyState } from '../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { PaymentService, PaymentSummary } from '../../core/payment/payment.service';

@Component({
  selector: 'app-payments-list-page',
  standalone: true,
  imports: [DecimalPipe, TableModule, PageHeader, StatusBadge, EmptyState, LoadingState, TranslatePipe],
  templateUrl: './payments-list-page.html',
})
export class PaymentsListPage implements OnInit {
  private readonly service = inject(PaymentService);
  private readonly router = inject(Router);

  protected readonly payments = signal<PaymentSummary[]>([]);
  protected readonly loading = signal(true);

  ngOnInit(): void {
    this.service.list().subscribe({
      next: (p) => { this.payments.set(p.content); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  open(id: string): void {
    void this.router.navigate(['/app/payments', id]);
  }
}
