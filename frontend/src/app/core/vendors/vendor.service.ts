import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService, PageResponse } from '../api/api.service';

export interface Vendor {
  id: string;
  legalName: string;
  displayName: string;
  taxId: string | null;
  email: string | null;
  phone: string | null;
  city: string | null;
  status: string;
  rating: number;
  onTimeDeliveryRate: number;
  qualityScore: number;
  responseTimeHours: number;
}

export interface OnboardVendorRequest {
  legalName: string;
  displayName: string;
  taxId?: string;
  email?: string;
  phone?: string;
  city?: string;
}

@Injectable({ providedIn: 'root' })
export class VendorService {
  private readonly api = inject(ApiService);

  list(status?: string, size = 100): Observable<PageResponse<Vendor>> {
    return this.api.get<PageResponse<Vendor>>('/vendors', { status, size });
  }

  onboard(request: OnboardVendorRequest): Observable<Vendor> {
    return this.api.post<Vendor>('/vendors', request);
  }

  approve(id: string): Observable<Vendor> {
    return this.api.post<Vendor>(`/vendors/${id}/approve`, {});
  }

  reject(id: string): Observable<Vendor> {
    return this.api.post<Vendor>(`/vendors/${id}/reject`, {});
  }
}
