import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe, DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputTextModule } from 'primeng/inputtext';
import { MessageService } from 'primeng/api';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { PaymentService, PaymentDetail } from '../../core/payment/payment.service';

@Component({
  selector: 'app-payment-detail-page',
  standalone: true,
  imports: [
    DecimalPipe, DatePipe, ReactiveFormsModule, RouterLink, ButtonModule, DialogModule,
    InputNumberModule, InputTextModule, StatusBadge, LoadingState, HasPermissionDirective, TranslatePipe,
  ],
  templateUrl: './payment-detail-page.html',
})
export class PaymentDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly service = inject(PaymentService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(MessageService);
  private readonly i18n = inject(TranslatePipe);

  protected readonly payment = signal<PaymentDetail | null>(null);
  protected readonly loading = signal(true);
  protected readonly refundVisible = signal(false);
  protected readonly refundForm = this.fb.nonNullable.group({
    amount: [0, [Validators.required, Validators.min(0.01)]],
    reason: [''],
  });

  private id!: string;

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('id')!;
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.service.get(this.id).subscribe({
      next: (p) => { this.payment.set(p); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  simulate(success: boolean): void {
    this.service.simulate(this.id, success).subscribe({
      next: (p) => {
        this.payment.set(p);
        this.toast.add({ severity: success ? 'success' : 'warn', summary: this.i18n.transform('payments.updated') });
      },
    });
  }

  openRefund(): void {
    const p = this.payment();
    this.refundForm.reset({ amount: p ? p.amount - p.refundedAmount : 0, reason: '' });
    this.refundVisible.set(true);
  }

  confirmRefund(): void {
    if (this.refundForm.invalid) { this.refundForm.markAllAsTouched(); return; }
    const v = this.refundForm.getRawValue();
    this.service.refund(this.id, v.amount, v.reason).subscribe({
      next: () => {
        this.refundVisible.set(false);
        this.toast.add({ severity: 'success', summary: this.i18n.transform('payments.refundDone') });
        this.load();
      },
    });
  }
}
