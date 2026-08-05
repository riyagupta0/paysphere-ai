import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { InputTextModule } from 'primeng/inputtext';
import { ButtonModule } from 'primeng/button';
import { MessageService } from 'primeng/api';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { EmptyState } from '../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../shared/components/loading-state/loading-state';
import { HasPermissionDirective } from '../../core/auth/has-permission.directive';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import {
  OrganizationService,
  Organization,
  Department,
} from '../../core/organization/organization.service';

@Component({
  selector: 'app-organization-page',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    InputTextModule,
    ButtonModule,
    PageHeader,
    EmptyState,
    LoadingState,
    HasPermissionDirective,
    TranslatePipe,
  ],
  templateUrl: './organization-page.html',
})
export class OrganizationPage implements OnInit {
  private readonly orgService = inject(OrganizationService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(MessageService);
  private readonly i18n = inject(TranslatePipe);

  protected readonly org = signal<Organization | null>(null);
  protected readonly departments = signal<Department[]>([]);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
  });

  ngOnInit(): void {
    this.orgService.current().subscribe({ next: (o) => this.org.set(o) });
    this.orgService.departments().subscribe({
      next: (d) => {
        this.departments.set(d);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  addDepartment(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    const name = this.form.getRawValue().name;
    this.orgService.createDepartment(name).subscribe({
      next: (dept) => {
        this.departments.update((list) => [...list, dept].sort((a, b) => a.name.localeCompare(b.name)));
        this.form.reset({ name: '' });
        this.saving.set(false);
        this.toast.add({ severity: 'success', summary: this.i18n.transform('organization.deptCreated') });
      },
      error: () => this.saving.set(false),
    });
  }
}
