import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TableModule } from 'primeng/table';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { MessageService } from 'primeng/api';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { EmptyState } from '../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { VendorService, Vendor } from '../../core/vendors/vendor.service';

@Component({
  selector: 'app-vendors-page',
  standalone: true,
  imports: [
    ReactiveFormsModule, TableModule, DialogModule, ButtonModule, InputTextModule,
    PageHeader, StatusBadge, EmptyState, LoadingState, HasPermissionDirective, TranslatePipe,
  ],
  templateUrl: './vendors-page.html',
})
export class VendorsPage implements OnInit {
  private readonly vendorService = inject(VendorService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(MessageService);
  private readonly i18n = inject(TranslatePipe);

  protected readonly vendors = signal<Vendor[]>([]);
  protected readonly loading = signal(true);
  protected readonly dialogVisible = signal(false);
  protected readonly saving = signal(false);

  protected readonly form = this.fb.nonNullable.group({
    legalName: ['', [Validators.required]],
    displayName: ['', [Validators.required]],
    taxId: [''],
    email: ['', [Validators.email]],
    phone: [''],
    city: [''],
  });

  ngOnInit(): void {
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.vendorService.list().subscribe({
      next: (page) => {
        this.vendors.set(page.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  openOnboard(): void {
    this.form.reset({ legalName: '', displayName: '', taxId: '', email: '', phone: '', city: '' });
    this.dialogVisible.set(true);
  }

  submitOnboard(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.vendorService.onboard(this.form.getRawValue()).subscribe({
      next: () => {
        this.saving.set(false);
        this.dialogVisible.set(false);
        this.toast.add({ severity: 'success', summary: this.i18n.transform('vendors.onboarded') });
        this.load();
      },
      error: () => this.saving.set(false),
    });
  }

  approve(v: Vendor): void {
    this.vendorService.approve(v.id).subscribe({
      next: () => {
        this.toast.add({ severity: 'success', summary: this.i18n.transform('vendors.approved') });
        this.load();
      },
    });
  }

  reject(v: Vendor): void {
    this.vendorService.reject(v.id).subscribe({ next: () => this.load() });
  }
}
