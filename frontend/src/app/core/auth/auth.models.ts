export interface LoginRequest {
  email: string;
  password: string;
}

export interface OrgRef {
  id: string;
  name: string;
}

export interface UserProfile {
  id: string;
  email: string;
  firstName: string | null;
  lastName: string | null;
  locale: string;
  organizationId: string | null;
  organizationName: string | null;
  organizations: OrgRef[];
  roles: string[];
  permissions: string[];
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserProfile;
}

export interface RegisterOrganizationRequest {
  organizationName: string;
  adminEmail: string;
  adminPassword: string;
  adminFirstName: string;
  adminLastName: string;
}
