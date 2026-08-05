import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api/api.service';

export interface Language {
  code: string;
  label: string;
  nativeLabel: string;
}

export interface Currency {
  code: string;
  symbol: string;
  label: string;
}

/** Fetches platform reference data from the backend (/api/v1/reference/*). */
@Injectable({ providedIn: 'root' })
export class ReferenceService {
  private readonly api = inject(ApiService);

  languages(): Observable<Language[]> {
    return this.api.get<Language[]>('/reference/languages');
  }

  currencies(): Observable<Currency[]> {
    return this.api.get<Currency[]>('/reference/currencies');
  }
}
