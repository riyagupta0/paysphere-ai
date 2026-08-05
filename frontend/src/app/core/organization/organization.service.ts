import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api/api.service';

export interface Organization {
  id: string;
  name: string;
  legalName: string | null;
  taxId: string | null;
  status: string;
  defaultCurrency: string;
  locale: string;
  timezone: string;
}

export interface Department {
  id: string;
  name: string;
}

@Injectable({ providedIn: 'root' })
export class OrganizationService {
  private readonly api = inject(ApiService);

  current(): Observable<Organization> {
    return this.api.get<Organization>('/organizations/current');
  }

  departments(): Observable<Department[]> {
    return this.api.get<Department[]>('/organizations/departments');
  }

  createDepartment(name: string): Observable<Department> {
    return this.api.post<Department>('/organizations/departments', { name });
  }
}
