import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from './auth.service';
import type { TokenResponse } from './auth.models';

const tokenResponse: TokenResponse = {
  accessToken: 'access-123',
  refreshToken: 'refresh-123',
  tokenType: 'Bearer',
  expiresInSeconds: 900,
  user: {
    id: 'u1',
    email: 'admin@demo.com',
    firstName: 'Aarav',
    lastName: 'Admin',
    locale: 'en',
    organizationId: 'org-1',
    organizationName: 'Acme',
    organizations: [{ id: 'org-1', name: 'Acme' }],
    roles: ['PLATFORM_ADMIN'],
    permissions: ['USER_VIEW', 'PO_APPROVE'],
  },
};

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [AuthService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('stores tokens and user on login', () => {
    service.login({ email: 'admin@demo.com', password: 'x' }).subscribe();
    const req = httpMock.expectOne('/api/v1/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush(tokenResponse);

    expect(service.accessToken).toBe('access-123');
    expect(service.isAuthenticated()).toBe(true);
    expect(service.hasPermission('PO_APPROVE')).toBe(true);
    expect(service.hasPermission('REFUND_APPROVE')).toBe(false);
  });

  it('clears state on logout and calls revoke', () => {
    service.login({ email: 'admin@demo.com', password: 'x' }).subscribe();
    httpMock.expectOne('/api/v1/auth/login').flush(tokenResponse);

    service.logout();
    const revoke = httpMock.expectOne('/api/v1/auth/logout');
    expect(revoke.request.method).toBe('POST');
    revoke.flush({});

    expect(service.accessToken).toBeNull();
    expect(service.isAuthenticated()).toBe(false);
  });
});
