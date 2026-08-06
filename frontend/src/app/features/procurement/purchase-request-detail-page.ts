import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { MessageService } from 'primeng/api';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { PurchaseRequestService, PurchaseRequestDetail } from '../../core/procurement/purchase-request.service';

@Component({
  selector: 'app-purchase-request-detail-page',
  standalone: true,
  imports: [
    ReactiveFormsModule, DecimalPipe, RouterLink, DialogModule, ButtonModule, InputTextModule,
    StatusBadge, LoadingState, HasPermissionDirective, TranslatePipe,
  ],
  templateUrl: './purchase-request-detail-page.html',
})
export class PurchaseRequestDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly service = inject(PurchaseRequestService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(MessageService);
  private readonly i18n = inject(TranslatePipe);

  protected readonly pr = signal<PurchaseRequestDetail | null>(null);
  protected readonly loading = signal(true);
  protected readonly rejectVisible = signal(false);
  protected readonly rejectForm = this.fb.nonNullable.group({
    reason: ['', [Validators.required]],
  });

  private id!: string;

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('id')!;
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.service.get(this.id).subscribe({
      next: (pr) => {
        this.pr.set(pr);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  submit(): void {
    this.service.submit(this.id).subscribe({
      next: (pr) => {
        this.pr.set(pr);
        this.toast.add({ severity: 'success', summary: this.i18n.transform('pr.submitted') });
      },
    });
  }

  approve(): void {
    this.service.approve(this.id).subscribe({
      next: (pr) => {
        this.pr.set(pr);
        this.toast.add({ severity: 'success', summary: this.i18n.transform('pr.approvedToast') });
      },
    });
  }

  openReject(): void {
    this.rejectForm.reset({ reason: '' });
    this.rejectVisible.set(true);
  }

  confirmReject(): void {
    if (this.rejectForm.invalid) {
      this.rejectForm.markAllAsTouched();
      return;
    }
    this.service.reject(this.id, this.rejectForm.getRawValue().reason).subscribe({
      next: (pr) => {
        this.pr.set(pr);
        this.rejectVisible.set(false);
      },
    });
  }
}
