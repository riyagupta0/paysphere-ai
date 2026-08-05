import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  provideHttpClientTesting,
  HttpTestingController,
} from '@angular/common/http/testing';
import { ReferenceService } from './reference.service';

describe('ReferenceService', () => {
  let service: ReferenceService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [ReferenceService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ReferenceService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('requests languages from the versioned reference endpoint', () => {
    const mock = [{ code: 'en', label: 'English', nativeLabel: 'English' }];
    let result: unknown;
    service.languages().subscribe((r) => (result = r));

    const req = httpMock.expectOne('/api/v1/reference/languages');
    expect(req.request.method).toBe('GET');
    req.flush(mock);

    expect(result).toEqual(mock);
  });

  it('requests currencies from the versioned reference endpoint', () => {
    service.currencies().subscribe();
    const req = httpMock.expectOne('/api/v1/reference/currencies');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });
});
