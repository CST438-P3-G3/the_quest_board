import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';

let accessToken: string | null = null;
let accessTokenLoaded = false;
const ACCESS_TOKEN_KEY = 'quest_board_access_token';

export type Organization = {
  id: string;
  name: string;
  description: string;
  role: string;
  createdAt: string;
};

export type OrganizationTask = {
  id: string;
  organizationId: string;
  organizationName: string;
  title: string;
  createdAt: string;
  completed: boolean;
};

function apiBaseUrl() {
  const value = Platform.OS === 'web'
    ? process.env.EXPO_PUBLIC_WEB_API_URL
    : process.env.EXPO_PUBLIC_NATIVE_API_URL;
  if (!value) throw new Error('The API address is missing from app configuration.');
  return value.replace(/\/$/, '');
}

export async function setAccessToken(token: string) {
  accessToken = token;
  accessTokenLoaded = true;
  if (Platform.OS === 'web') window.localStorage.setItem(ACCESS_TOKEN_KEY, token);
  else await SecureStore.setItemAsync(ACCESS_TOKEN_KEY, token);
}

async function getAccessToken() {
  if (!accessTokenLoaded) {
    accessToken = Platform.OS === 'web'
      ? window.localStorage.getItem(ACCESS_TOKEN_KEY)
      : await SecureStore.getItemAsync(ACCESS_TOKEN_KEY);
    accessTokenLoaded = true;
  }
  return accessToken;
}

async function clearAccessToken() {
  accessToken = null;
  accessTokenLoaded = true;
  if (Platform.OS === 'web') window.localStorage.removeItem(ACCESS_TOKEN_KEY);
  else await SecureStore.deleteItemAsync(ACCESS_TOKEN_KEY);
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = await getAccessToken();
  if (!token) throw new Error('Please sign in again to continue.');
  const response = await fetch(`${apiBaseUrl()}${path}`, {
    ...init,
    headers: {
      Accept: 'application/json, application/problem+json',
      Authorization: `Bearer ${token}`,
      ...(init.body ? { 'Content-Type': 'application/json' } : {}),
      ...init.headers,
    },
  });
  if (response.status === 401) {
    await clearAccessToken();
    throw new Error('Your session expired. Please sign in again.');
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null) as { detail?: string; title?: string } | null;
    throw new Error(problem?.detail ?? problem?.title ?? `Request failed (${response.status}).`);
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}

export function getOrganizations() { return request<Organization[]>('/organizations'); }

export function getMyTasks() { return request<OrganizationTask[]>('/organizations/tasks'); }

export function getOrganizationTasks(id: string) {
  return request<OrganizationTask[]>(`/organizations/${id}/tasks`);
}

export function createOrganizationTask(id: string, title: string) {
  return request<OrganizationTask>(`/organizations/${id}/tasks`, {
    method: 'POST', body: JSON.stringify({ title }),
  });
}

export function deleteOrganizationTask(organizationId: string, taskId: string) {
  return request<void>(`/organizations/${organizationId}/tasks/${taskId}`, { method: 'DELETE' });
}

export function updateOrganization(id: string, values: { name: string; description: string }) {
  return request<Organization>(`/organizations/${id}`, {
    method: 'PUT', body: JSON.stringify(values),
  });
}

export function setTaskCompletion(id: string, completed: boolean) {
  return request<void>(`/organizations/tasks/${id}/completion`, {
    method: 'PUT', body: JSON.stringify({ completed }),
  });
}

export function deleteOrganization(id: string) {
  return request<void>(`/organizations/${id}`, { method: 'DELETE' });
}

export function leaveOrganization(id: string) {
  return request<void>(`/organizations/${id}/membership/me`, { method: 'DELETE' });
}

export function createOrganization(values: { name: string; description: string }) {
  return request<Organization>('/organizations', { method: 'POST', body: JSON.stringify(values) });
}
