import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService, PageResponse } from '../api/api.service';

export interface PrItem {
  id?: string;
  productId?: string | null;
  description: string;
  quantity: number;
  estimatedUnitPrice: number;
  lineTotal?: number;
}

export interface ApprovalStep {
  stepOrder: number;
  requiredRole: string;
  status: string;
  approverId: string | null;
  reason: string | null;
  actedAt: string | null;
}

export interface PurchaseRequestSummary {
  id: string;
  title: string;
  status: string;
  totalEstimate: number;
  currency: string;
  requesterId: string;
  createdAt: string;
}

export interface PurchaseRequestDetail extends PurchaseRequestSummary {
  justification: string | null;
  departmentId: string | null;
  submittedAt: string | null;
  items: PrItem[];
  approvalSteps: ApprovalStep[];
}

export interface CreatePurchaseRequest {
  title: string;
  justification?: string;
  departmentId?: string;
  items: PrItem[];
}

@Injectable({ providedIn: 'root' })
export class PurchaseRequestService {
  private readonly api = inject(ApiService);

  list(status?: string): Observable<PageResponse<PurchaseRequestSummary>> {
    return this.api.get<PageResponse<PurchaseRequestSummary>>('/purchase-requests', { status, size: 100 });
  }

  get(id: string): Observable<PurchaseRequestDetail> {
    return this.api.get<PurchaseRequestDetail>(`/purchase-requests/${id}`);
  }

  create(request: CreatePurchaseRequest): Observable<PurchaseRequestDetail> {
    return this.api.post<PurchaseRequestDetail>('/purchase-requests', request);
  }

  submit(id: string): Observable<PurchaseRequestDetail> {
    return this.api.post<PurchaseRequestDetail>(`/purchase-requests/${id}/submit`, {});
  }

  approve(id: string): Observable<PurchaseRequestDetail> {
    return this.api.post<PurchaseRequestDetail>(`/purchase-requests/${id}/approve`, {});
  }

  reject(id: string, reason: string): Observable<PurchaseRequestDetail> {
    return this.api.post<PurchaseRequestDetail>(`/purchase-requests/${id}/reject`, { reason });
  }
}
