import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService, PageResponse } from '../api/api.service';

export interface PoItem {
  id: string;
  productId: string | null;
  description: string;
  quantity: number;
  receivedQty: number;
  unitPrice: number;
  taxRate: number;
  lineTotal: number;
}
export interface PoSummary {
  id: string;
  poNumber: string;
  vendorId: string;
  vendorName: string | null;
  status: string;
  total: number;
  currency: string;
  createdAt: string;
}
export interface PoDetail extends PoSummary {
  subtotal: number;
  tax: number;
  shipping: number;
  notes: string | null;
  rfqId: string | null;
  quotationId: string | null;
  items: PoItem[];
}

@Injectable({ providedIn: 'root' })
export class PurchaseOrderService {
  private readonly api = inject(ApiService);

  list(): Observable<PageResponse<PoSummary>> {
    return this.api.get<PageResponse<PoSummary>>('/purchase-orders', { size: 100 });
  }
  get(id: string): Observable<PoDetail> {
    return this.api.get<PoDetail>(`/purchase-orders/${id}`);
  }
  create(body: unknown): Observable<PoDetail> {
    return this.api.post<PoDetail>('/purchase-orders', body);
  }
  fromQuotation(rfqId: string, quotationId: string): Observable<PoDetail> {
    return this.api.post<PoDetail>('/purchase-orders/from-quotation', { rfqId, quotationId });
  }
  transition(id: string, action: 'submit' | 'approve' | 'send' | 'acknowledge' | 'cancel'): Observable<PoDetail> {
    return this.api.post<PoDetail>(`/purchase-orders/${id}/${action}`, {});
  }
}
