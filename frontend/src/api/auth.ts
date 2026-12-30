import { apiFetch, setAccessToken } from './client';

export interface UserProfile {
  id: number;
  name: string;
  email: string;
  role: 'USER' | 'ADMIN';
  createdAt: string;
}

export interface TokenResponse {
  accessToken: string;
  expiresInSeconds: number;
  user: UserProfile;
}

export async function login(email: string, password: string): Promise<TokenResponse> {
  const data = await apiFetch<TokenResponse>('/api/v1/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  }, false);
  setAccessToken(data.accessToken);
  return data;
}

export async function register(name: string, email: string, password: string): Promise<TokenResponse> {
  const data = await apiFetch<TokenResponse>('/api/v1/auth/register', {
    method: 'POST',
    body: JSON.stringify({ name, email, password }),
  }, false);
  setAccessToken(data.accessToken);
  return data;
}

export async function refreshSession(): Promise<TokenResponse | null> {
  try {
    const data = await apiFetch<TokenResponse>('/api/v1/auth/refresh', { method: 'POST' }, false);
    setAccessToken(data.accessToken);
    return data;
  } catch {
    setAccessToken(null);
    return null;
  }
}

export async function logout(): Promise<void> {
  try {
    await apiFetch('/api/v1/auth/logout', { method: 'POST' }, false);
  } finally {
    setAccessToken(null);
  }
}
