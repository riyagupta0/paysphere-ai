import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { CatalogService } from './catalog.service';

describe('CatalogService', () => {
  let service: CatalogService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [CatalogService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CatalogService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('sends full-text query + category to the products endpoint', () => {
    service.searchProducts({ q: 'laptop', categoryId: 'cat-1' }).subscribe();
    const req = httpMock.expectOne((r) => r.url === '/api/v1/products');
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('q')).toBe('laptop');
    expect(req.request.params.get('categoryId')).toBe('cat-1');
    req.flush({ content: [], page: 0, size: 50, totalElements: 0, totalPages: 0, first: true, last: true });
  });

  it('creates a product via POST', () => {
    service.createProduct({ vendorId: 'v1', sku: 'S1', name: 'Item', price: 10 }).subscribe();
    const req = httpMock.expectOne('/api/v1/products');
    expect(req.request.method).toBe('POST');
    expect(req.request.body.sku).toBe('S1');
    req.flush({});
  });
});
