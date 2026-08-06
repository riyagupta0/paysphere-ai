import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api/api';
import { ApiService, PageResponse } from '../api/api.service';

export interface CheckoutData {
  paymentId: string;
  provider: string;
  providerOrderId: string;
  checkoutKey: string;
  amount: number;
  currency: string;
  status: string;
}
export interface PaymentAttempt {
  attemptNo: number;
  status: string;
  failureCode: string | null;
  createdAt: string;
}
export interface Refund {
  id: string;
  amount: number;
  status: string;
  reason: string | null;
  createdAt: string;
}
export interface PaymentSummary {
  id: string;
  poId: string | null;
  provider: string;
  status: string;
  amount: number;
  refundedAmount: number;
  currency: string;
  createdAt: string;
}
export interface PaymentDetail extends PaymentSummary {
  providerOrderId: string;
  providerPaymentId: string | null;
  failureCode: string | null;
  attempts: PaymentAttempt[];
  refunds: Refund[];
}

@Injectable({ providedIn: 'root' })
export class PaymentService {
  private readonly api = inject(ApiService);
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);

  /** Create a gateway order for a PO. Sends a fresh idempotency key. */
  createOrder(poId: string): Observable<CheckoutData> {
    const key = (crypto as Crypto).randomUUID();
    return this.http.post<CheckoutData>(`${this.baseUrl}/payments/create-order`, { poId }, {
      headers: { 'Idempotency-Key': key },
    });
  }

  list(): Observable<PageResponse<PaymentSummary>> {
    return this.api.get<PageResponse<PaymentSummary>>('/payments', { size: 100 });
  }
  get(id: string): Observable<PaymentDetail> {
    return this.api.get<PaymentDetail>(`/payments/${id}`);
  }
  simulate(id: string, success: boolean): Observable<PaymentDetail> {
    return this.api.post<PaymentDetail>(`/payments/${id}/simulate`, { success });
  }
  refund(id: string, amount: number, reason: string): Observable<Refund> {
    return this.api.post<Refund>(`/payments/${id}/refund`, { amount, reason });
  }
}
