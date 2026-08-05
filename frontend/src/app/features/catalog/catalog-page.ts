import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TableModule } from 'primeng/table';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { InputNumberModule } from 'primeng/inputnumber';
import { MessageService } from 'primeng/api';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { EmptyState } from '../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { CatalogService, Product, Category } from '../../core/catalog/catalog.service';
import { VendorService } from '../../core/vendors/vendor.service';

interface Option {
  label: string;
  value: string;
}

@Component({
  selector: 'app-catalog-page',
  standalone: true,
  imports: [
    ReactiveFormsModule, DecimalPipe, TableModule, DialogModule, ButtonModule, InputTextModule,
    SelectModule, InputNumberModule, PageHeader, StatusBadge, EmptyState, LoadingState,
    HasPermissionDirective, TranslatePipe,
  ],
  templateUrl: './catalog-page.html',
})
export class CatalogPage implements OnInit {
  private readonly catalog = inject(CatalogService);
  private readonly vendors = inject(VendorService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(MessageService);
  private readonly i18n = inject(TranslatePipe);

  protected readonly products = signal<Product[]>([]);
  protected readonly categoryOptions = signal<Option[]>([]);
  protected readonly vendorOptions = signal<Option[]>([]);
  protected readonly loading = signal(true);
  protected readonly dialogVisible = signal(false);
  protected readonly saving = signal(false);

  protected readonly filterForm = this.fb.nonNullable.group({
    q: [''],
    categoryId: [''],
  });

  protected readonly createForm = this.fb.nonNullable.group({
    vendorId: ['', [Validators.required]],
    categoryId: [''],
    sku: ['', [Validators.required]],
    name: ['', [Validators.required]],
    price: [0, [Validators.required, Validators.min(0)]],
    taxRate: [18],
    moq: [1],
  });

  ngOnInit(): void {
    this.catalog.categories().subscribe({
      next: (cats: Category[]) =>
        this.categoryOptions.set(cats.map((c) => ({ label: c.name, value: c.id }))),
    });
    this.vendors.list('APPROVED').subscribe({
      next: (page) =>
        this.vendorOptions.set(page.content.map((v) => ({ label: v.displayName, value: v.id }))),
    });
    this.search();
  }

  search(): void {
    this.loading.set(true);
    const { q, categoryId } = this.filterForm.getRawValue();
    this.catalog.searchProducts({ q: q || undefined, categoryId: categoryId || undefined }).subscribe({
      next: (page) => {
        this.products.set(page.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  openCreate(): void {
    this.createForm.reset({ vendorId: '', categoryId: '', sku: '', name: '', price: 0, taxRate: 18, moq: 1 });
    this.dialogVisible.set(true);
  }

  submitCreate(): void {
    if (this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    const v = this.createForm.getRawValue();
    this.catalog
      .createProduct({
        vendorId: v.vendorId,
        categoryId: v.categoryId || undefined,
        sku: v.sku,
        name: v.name,
        price: v.price,
        taxRate: v.taxRate,
        moq: v.moq,
      })
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.dialogVisible.set(false);
          this.toast.add({ severity: 'success', summary: this.i18n.transform('catalog.created') });
          this.search();
        },
        error: () => this.saving.set(false),
      });
  }
}
