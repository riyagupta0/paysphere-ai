import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { TableModule } from 'primeng/table';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { InputNumberModule } from 'primeng/inputnumber';
import { MessageService } from 'primeng/api';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { EmptyState } from '../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { PurchaseRequestService, PurchaseRequestSummary } from '../../core/procurement/purchase-request.service';

@Component({
  selector: 'app-purchase-requests-page',
  standalone: true,
  imports: [
    ReactiveFormsModule, DecimalPipe, TableModule, DialogModule, ButtonModule, InputTextModule,
    InputNumberModule, PageHeader, StatusBadge, EmptyState, LoadingState, HasPermissionDirective, TranslatePipe,
  ],
  templateUrl: './purchase-requests-page.html',
})
export class PurchaseRequestsPage implements OnInit {
  private readonly service = inject(PurchaseRequestService);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly toast = inject(MessageService);
  private readonly i18n = inject(TranslatePipe);

  protected readonly requests = signal<PurchaseRequestSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly dialogVisible = signal(false);
  protected readonly saving = signal(false);

  protected readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required]],
    justification: [''],
    items: this.fb.array([this.itemGroup()]),
  });

  get items(): FormArray {
    return this.form.get('items') as FormArray;
  }

  private itemGroup() {
    return this.fb.nonNullable.group({
      description: ['', [Validators.required]],
      quantity: [1, [Validators.required, Validators.min(1)]],
      estimatedUnitPrice: [0, [Validators.min(0)]],
    });
  }

  ngOnInit(): void {
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.service.list().subscribe({
      next: (page) => {
        this.requests.set(page.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  open(id: string): void {
    void this.router.navigate(['/app/purchase-requests', id]);
  }

  openCreate(): void {
    this.form.reset({ title: '', justification: '' });
    this.items.clear();
    this.items.push(this.itemGroup());
    this.dialogVisible.set(true);
  }

  addItem(): void {
    this.items.push(this.itemGroup());
  }

  removeItem(i: number): void {
    if (this.items.length > 1) {
      this.items.removeAt(i);
    }
  }

  estimatedTotal(): number {
    return this.items.controls.reduce((sum, c) => {
      const v = c.getRawValue() as { quantity: number; estimatedUnitPrice: number };
      return sum + (v.quantity || 0) * (v.estimatedUnitPrice || 0);
    }, 0);
  }

  submitCreate(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.service.create(this.form.getRawValue()).subscribe({
      next: (pr) => {
        this.saving.set(false);
        this.dialogVisible.set(false);
        this.toast.add({ severity: 'success', summary: this.i18n.transform('pr.created') });
        this.open(pr.id);
      },
      error: () => this.saving.set(false),
    });
  }
}
