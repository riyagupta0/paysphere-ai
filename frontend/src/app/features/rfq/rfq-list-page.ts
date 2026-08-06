import { Component, OnInit, inject, signal } from '@angular/core';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { TableModule } from 'primeng/table';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { InputNumberModule } from 'primeng/inputnumber';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { EmptyState } from '../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { RfqService, RfqSummary } from '../../core/rfq/rfq.service';

@Component({
  selector: 'app-rfq-list-page',
  standalone: true,
  imports: [
    ReactiveFormsModule, TableModule, DialogModule, ButtonModule, InputTextModule, InputNumberModule,
    PageHeader, StatusBadge, EmptyState, LoadingState, HasPermissionDirective, TranslatePipe,
  ],
  templateUrl: './rfq-list-page.html',
})
export class RfqListPage implements OnInit {
  private readonly service = inject(RfqService);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);

  protected readonly rfqs = signal<RfqSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly dialogVisible = signal(false);
  protected readonly saving = signal(false);

  protected readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required]],
    deliveryLocation: [''],
    items: this.fb.array([this.itemGroup()]),
  });

  get items(): FormArray {
    return this.form.get('items') as FormArray;
  }

  private itemGroup() {
    return this.fb.nonNullable.group({
      description: ['', [Validators.required]],
      quantity: [1, [Validators.required, Validators.min(1)]],
    });
  }

  ngOnInit(): void {
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.service.list().subscribe({
      next: (p) => {
        this.rfqs.set(p.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  open(id: string): void {
    void this.router.navigate(['/app/rfqs', id]);
  }

  openCreate(): void {
    this.form.reset({ title: '', deliveryLocation: '' });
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

  submitCreate(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.service.create(this.form.getRawValue()).subscribe({
      next: (rfq) => {
        this.saving.set(false);
        this.dialogVisible.set(false);
        this.open(rfq.id);
      },
      error: () => this.saving.set(false),
    });
  }
}
