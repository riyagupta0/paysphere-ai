import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { TableModule } from 'primeng/table';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { InputNumberModule } from 'primeng/inputnumber';
import { SelectModule } from 'primeng/select';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { EmptyState } from '../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { PurchaseOrderService, PoSummary } from '../../core/order/purchase-order.service';
import { VendorService } from '../../core/vendors/vendor.service';

interface Option { label: string; value: string; }

@Component({
  selector: 'app-po-list-page',
  standalone: true,
  imports: [
    ReactiveFormsModule, DecimalPipe, TableModule, DialogModule, ButtonModule, InputTextModule,
    InputNumberModule, SelectModule, PageHeader, StatusBadge, EmptyState, LoadingState,
    HasPermissionDirective, TranslatePipe,
  ],
  templateUrl: './po-list-page.html',
})
export class PoListPage implements OnInit {
  private readonly service = inject(PurchaseOrderService);
  private readonly vendors = inject(VendorService);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);

  protected readonly pos = signal<PoSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly dialogVisible = signal(false);
  protected readonly saving = signal(false);
  protected readonly vendorOptions = signal<Option[]>([]);

  protected readonly form = this.fb.nonNullable.group({
    vendorId: ['', [Validators.required]],
    shipping: [0],
    items: this.fb.array([this.itemGroup()]),
  });

  get items(): FormArray {
    return this.form.get('items') as FormArray;
  }

  private itemGroup() {
    return this.fb.nonNullable.group({
      description: ['', [Validators.required]],
      quantity: [1, [Validators.required, Validators.min(1)]],
      unitPrice: [0, [Validators.required, Validators.min(0)]],
      taxRate: [18],
    });
  }

  ngOnInit(): void {
    this.vendors.list('APPROVED').subscribe({
      next: (p) => this.vendorOptions.set(p.content.map((v) => ({ label: v.displayName, value: v.id }))),
    });
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.service.list().subscribe({
      next: (p) => { this.pos.set(p.content); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  open(id: string): void {
    void this.router.navigate(['/app/purchase-orders', id]);
  }

  openCreate(): void {
    this.form.reset({ vendorId: '', shipping: 0 });
    this.items.clear();
    this.items.push(this.itemGroup());
    this.dialogVisible.set(true);
  }
  addItem(): void { this.items.push(this.itemGroup()); }
  removeItem(i: number): void { if (this.items.length > 1) this.items.removeAt(i); }

  submitCreate(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.saving.set(true);
    this.service.create(this.form.getRawValue()).subscribe({
      next: (po) => { this.saving.set(false); this.dialogVisible.set(false); this.open(po.id); },
      error: () => this.saving.set(false),
    });
  }
}
