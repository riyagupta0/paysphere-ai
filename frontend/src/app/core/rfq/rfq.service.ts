import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService, PageResponse } from '../api/api.service';

export interface RfqItem {
  id: string;
  productId: string | null;
  description: string;
  quantity: number;
  targetPrice: number | null;
}
export interface InvitedVendor {
  vendorId: string;
  vendorName: string | null;
  status: string;
}
export interface QuotationLine {
  rfqItemId: string;
  unitPrice: number;
  discount: number;
  taxRate: number;
  leadDays: number;
  lineTotal: number;
}
export interface Quotation {
  id: string;
  vendorId: string;
  vendorName: string | null;
  version: number;
  status: string;
  subtotal: number;
  tax: number;
  shipping: number;
  total: number;
  currency: string;
  lines: QuotationLine[];
}
export interface RfqSummary {
  id: string;
  rfqNumber: string;
  title: string;
  status: string;
  itemCount: number;
  vendorCount: number;
  createdAt: string;
}
export interface RfqDetail extends RfqSummary {
  deliveryLocation: string | null;
  notes: string | null;
  dueAt: string | null;
  items: RfqItem[];
  vendors: InvitedVendor[];
  quotations: Quotation[];
}
export interface CompareRow {
  quotationId: string;
  vendorId: string;
  vendorName: string | null;
  rating: number | null;
  onTimeDeliveryRate: number | null;
  subtotal: number;
  tax: number;
  shipping: number;
  total: number;
  maxLeadDays: number;
  lowestTotal: boolean;
}

@Injectable({ providedIn: 'root' })
export class RfqService {
  private readonly api = inject(ApiService);

  list(): Observable<PageResponse<RfqSummary>> {
    return this.api.get<PageResponse<RfqSummary>>('/rfqs', { size: 100 });
  }
  get(id: string): Observable<RfqDetail> {
    return this.api.get<RfqDetail>(`/rfqs/${id}`);
  }
  create(body: { title: string; deliveryLocation?: string; items: { description: string; quantity: number }[] }) {
    return this.api.post<RfqDetail>('/rfqs', body);
  }
  invite(id: string, vendorIds: string[]): Observable<RfqDetail> {
    return this.api.post<RfqDetail>(`/rfqs/${id}/vendors`, { vendorIds });
  }
  publish(id: string): Observable<RfqDetail> {
    return this.api.post<RfqDetail>(`/rfqs/${id}/publish`, {});
  }
  submitQuotation(id: string, body: unknown): Observable<Quotation> {
    return this.api.post<Quotation>(`/rfqs/${id}/quotations`, body);
  }
  compare(id: string): Observable<CompareRow[]> {
    return this.api.get<CompareRow[]>(`/rfqs/${id}/compare`);
  }
  award(id: string, quotationId: string): Observable<RfqDetail> {
    return this.api.post<RfqDetail>(`/rfqs/${id}/award`, { quotationId });
  }
}
