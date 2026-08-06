import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { MessageService } from 'primeng/api';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { PurchaseOrderService, PoDetail } from '../../core/order/purchase-order.service';
import { PaymentService } from '../../core/payment/payment.service';

@Component({
  selector: 'app-po-detail-page',
  standalone: true,
  imports: [DecimalPipe, RouterLink, ButtonModule, StatusBadge, LoadingState, HasPermissionDirective, TranslatePipe],
  templateUrl: './po-detail-page.html',
})
export class PoDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly service = inject(PurchaseOrderService);
  private readonly payments = inject(PaymentService);
  private readonly toast = inject(MessageService);
  private readonly i18n = inject(TranslatePipe);

  protected readonly po = signal<PoDetail | null>(null);
  protected readonly loading = signal(true);
  private id!: string;

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('id')!;
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.service.get(this.id).subscribe({
      next: (po) => { this.po.set(po); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  act(action: 'submit' | 'approve' | 'send' | 'acknowledge' | 'cancel'): void {
    this.service.transition(this.id, action).subscribe({
      next: (po) => {
        this.po.set(po);
        this.toast.add({ severity: 'success', summary: this.i18n.transform('po.updated') });
      },
    });
  }

  pay(): void {
    this.payments.createOrder(this.id).subscribe({
      next: (checkout) => void this.router.navigate(['/app/payments', checkout.paymentId]),
    });
  }
}
