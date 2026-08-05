import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService, PageResponse } from '../api/api.service';

export interface Category {
  id: string;
  parentId: string | null;
  code: string;
  name: string;
}

export interface Product {
  id: string;
  sku: string;
  name: string;
  description: string | null;
  price: number;
  currency: string;
  taxRate: number;
  moq: number;
  leadTimeDays: number;
  warrantyMonths: number;
  primaryImageUrl: string | null;
  status: string;
  vendorId: string;
  vendorName: string | null;
  categoryId: string | null;
  categoryName: string | null;
}

export interface ProductSearch {
  q?: string;
  categoryId?: string;
  vendorId?: string;
  status?: string;
  page?: number;
  size?: number;
}

export interface CreateProductRequest {
  vendorId: string;
  categoryId?: string;
  sku: string;
  name: string;
  description?: string;
  price: number;
  taxRate?: number;
  moq?: number;
  leadTimeDays?: number;
  warrantyMonths?: number;
}

@Injectable({ providedIn: 'root' })
export class CatalogService {
  private readonly api = inject(ApiService);

  categories(): Observable<Category[]> {
    return this.api.get<Category[]>('/categories');
  }

  searchProducts(search: ProductSearch): Observable<PageResponse<Product>> {
    return this.api.get<PageResponse<Product>>('/products', {
      q: search.q,
      categoryId: search.categoryId,
      vendorId: search.vendorId,
      status: search.status,
      page: search.page ?? 0,
      size: search.size ?? 50,
    });
  }

  createProduct(request: CreateProductRequest): Observable<Product> {
    return this.api.post<Product>('/products', request);
  }
}
