import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { API_BASE_URL } from '../api/api';
import {
  LoginRequest,
  RegisterOrganizationRequest,
  TokenResponse,
  UserProfile,
} from './auth.models';

const ACCESS_KEY = 'paysphere.access';
const REFRESH_KEY = 'paysphere.refresh';
const USER_KEY = 'paysphere.user';

/**
 * Client-side auth state + token lifecycle.
 *
 * NOTE: tokens are kept in localStorage for demo simplicity. A hardened production
 * setup would use httpOnly, SameSite cookies to mitigate XSS token theft. The backend
 * remains the sole authorization boundary regardless.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);

  private readonly _user = signal<UserProfile | null>(this.readUser());
  readonly user = this._user.asReadonly();
  readonly isAuthenticated = computed(() => this._user() !== null && !!this.accessToken);
  readonly permissions = computed(() => new Set(this._user()?.permissions ?? []));
  readonly organizations = computed(() => this._user()?.organizations ?? []);
  readonly activeOrganizationName = computed(() => this._user()?.organizationName ?? null);

  get accessToken(): string | null {
    return localStorage.getItem(ACCESS_KEY);
  }

  get refreshToken(): string | null {
    return localStorage.getItem(REFRESH_KEY);
  }

  login(credentials: LoginRequest): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>(`${this.baseUrl}/auth/login`, credentials)
      .pipe(tap((res) => this.store(res)));
  }

  refresh(): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>(`${this.baseUrl}/auth/refresh`, { refreshToken: this.refreshToken })
      .pipe(tap((res) => this.store(res)));
  }

  register(request: RegisterOrganizationRequest): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>(`${this.baseUrl}/auth/register`, request)
      .pipe(tap((res) => this.store(res)));
  }

  /** Switch the active organization; the backend re-issues tokens for the new tenant. */
  switchOrganization(organizationId: string): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>(`${this.baseUrl}/organizations/switch`, { organizationId })
      .pipe(tap((res) => this.store(res)));
  }

  logout(): void {
    const token = this.refreshToken;
    if (token) {
      // Best-effort server-side revocation; ignore result.
      this.http.post(`${this.baseUrl}/auth/logout`, { refreshToken: token }).subscribe({
        error: () => {},
      });
    }
    this.clear();
  }

  hasPermission(permission: string): boolean {
    return this.permissions().has(permission);
  }

  hasAnyPermission(permissions: string[]): boolean {
    const set = this.permissions();
    return permissions.some((p) => set.has(p));
  }

  private store(res: TokenResponse): void {
    localStorage.setItem(ACCESS_KEY, res.accessToken);
    localStorage.setItem(REFRESH_KEY, res.refreshToken);
    localStorage.setItem(USER_KEY, JSON.stringify(res.user));
    this._user.set(res.user);
  }

  private clear(): void {
    localStorage.removeItem(ACCESS_KEY);
    localStorage.removeItem(REFRESH_KEY);
    localStorage.removeItem(USER_KEY);
    this._user.set(null);
  }

  private readUser(): UserProfile | null {
    const raw = localStorage.getItem(USER_KEY);
    try {
      return raw ? (JSON.parse(raw) as UserProfile) : null;
    } catch {
      return null;
    }
  }
}
