import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormArray, FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TableModule } from 'primeng/table';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { SelectModule } from 'primeng/select';
import { MultiSelectModule } from 'primeng/multiselect';
import { InputNumberModule } from 'primeng/inputnumber';
import { MessageService } from 'primeng/api';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { RfqService, RfqDetail, CompareRow } from '../../core/rfq/rfq.service';
import { VendorService } from '../../core/vendors/vendor.service';
import { PurchaseOrderService } from '../../core/order/purchase-order.service';

interface Option { label: string; value: string; }

@Component({
  selector: 'app-rfq-detail-page',
  standalone: true,
  imports: [
    ReactiveFormsModule, FormsModule, DecimalPipe, RouterLink, TableModule, DialogModule, ButtonModule, SelectModule,
    MultiSelectModule, InputNumberModule, StatusBadge, LoadingState, HasPermissionDirective, TranslatePipe,
  ],
  templateUrl: './rfq-detail-page.html',
})
export class RfqDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly service = inject(RfqService);
  private readonly vendors = inject(VendorService);
  private readonly poService = inject(PurchaseOrderService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(MessageService);
  private readonly i18n = inject(TranslatePipe);

  protected readonly rfq = signal<RfqDetail | null>(null);
  protected readonly compareRows = signal<CompareRow[]>([]);
  protected readonly loading = signal(true);
  protected readonly approvedVendors = signal<Option[]>([]);

  protected readonly inviteVisible = signal(false);
  protected readonly quoteVisible = signal(false);
  protected inviteSelection: string[] = [];

  protected readonly quoteForm = this.fb.nonNullable.group({
    vendorId: ['', [Validators.required]],
    shipping: [0],
    lines: this.fb.array([] as ReturnType<RfqDetailPage['lineGroup']>[]),
  });

  private id!: string;

  get quoteLines(): FormArray {
    return this.quoteForm.get('lines') as FormArray;
  }

  private lineGroup(rfqItemId: string, description: string) {
    return this.fb.nonNullable.group({
      rfqItemId: [rfqItemId],
      description: [{ value: description, disabled: true }],
      unitPrice: [0, [Validators.required, Validators.min(0)]],
      taxRate: [18],
      leadDays: [7],
    });
  }

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('id')!;
    this.vendors.list('APPROVED').subscribe({
      next: (p) => this.approvedVendors.set(p.content.map((v) => ({ label: v.displayName, value: v.id }))),
    });
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.service.get(this.id).subscribe({
      next: (rfq) => {
        this.rfq.set(rfq);
        this.loading.set(false);
        if (rfq.status === 'PUBLISHED' || rfq.status === 'AWARDED') {
          this.service.compare(this.id).subscribe({ next: (rows) => this.compareRows.set(rows) });
        }
      },
      error: () => this.loading.set(false),
    });
  }

  // ---- invite ----
  openInvite(): void {
    this.inviteSelection = [];
    this.inviteVisible.set(true);
  }
  confirmInvite(): void {
    if (!this.inviteSelection.length) {
      return;
    }
    this.service.invite(this.id, this.inviteSelection).subscribe({
      next: (rfq) => {
        this.rfq.set(rfq);
        this.inviteVisible.set(false);
      },
    });
  }

  publish(): void {
    this.service.publish(this.id).subscribe({
      next: () => {
        this.toast.add({ severity: 'success', summary: this.i18n.transform('rfq.published') });
        this.load();
      },
    });
  }

  // ---- quotation ----
  openQuote(): void {
    const rfq = this.rfq();
    if (!rfq) {
      return;
    }
    this.quoteForm.reset({ vendorId: '', shipping: 0 });
    this.quoteLines.clear();
    rfq.items.forEach((it) => this.quoteLines.push(this.lineGroup(it.id, it.description)));
    this.quoteVisible.set(true);
  }
  submitQuote(): void {
    if (this.quoteForm.invalid) {
      this.quoteForm.markAllAsTouched();
      return;
    }
    const raw = this.quoteForm.getRawValue();
    const body = {
      vendorId: raw.vendorId,
      shipping: raw.shipping,
      lines: (raw.lines as { rfqItemId: string; unitPrice: number; taxRate: number; leadDays: number }[]).map((l) => ({
        rfqItemId: l.rfqItemId,
        unitPrice: l.unitPrice,
        taxRate: l.taxRate,
        leadDays: l.leadDays,
      })),
    };
    this.service.submitQuotation(this.id, body).subscribe({
      next: () => {
        this.quoteVisible.set(false);
        this.toast.add({ severity: 'success', summary: this.i18n.transform('rfq.quoteSubmitted') });
        this.load();
      },
    });
  }

  award(row: CompareRow): void {
    this.service.award(this.id, row.quotationId).subscribe({
      next: (rfq) => {
        this.rfq.set(rfq);
        this.toast.add({ severity: 'success', summary: this.i18n.transform('rfq.awarded') });
        this.load();
      },
    });
  }

  /** After award, generate a purchase order from the accepted quotation. */
  generatePo(): void {
    const rfq = this.rfq();
    const accepted = rfq?.quotations.find((q) => q.status === 'ACCEPTED');
    if (!rfq || !accepted) {
      return;
    }
    this.poService.fromQuotation(rfq.id, accepted.id).subscribe({
      next: (po) => void this.router.navigate(['/app/purchase-orders', po.id]),
    });
  }
}
