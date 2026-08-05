import { InjectionToken } from '@angular/core';

/**
 * Base path for all backend calls. In dev, requests to /api/* are proxied to the
 * Spring Boot server (see proxy.conf.json) so there are no CORS concerns and no
 * secrets or absolute hosts are baked into the client.
 */
export const API_BASE_URL = new InjectionToken<string>('API_BASE_URL', {
  providedIn: 'root',
  factory: () => '/api/v1',
});
