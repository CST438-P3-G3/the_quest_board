import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';
import { createApiRequester } from './api-requester.mjs';

let accessToken: string | null = null;
let accessTokenLoaded = false;
const ACCESS_TOKEN_KEY = 'quest_board_access_token';

/** Organization returned by the authenticated organization API. */
export type Organization = {
  id: string;
  name: string;
  description: string;
  role: string;
  createdAt: string;
};

function apiBaseUrl() {
  const value = Platform.OS === 'web'
    ? process.env.EXPO_PUBLIC_WEB_API_URL
    : process.env.EXPO_PUBLIC_NATIVE_API_URL;
  if (!value) throw new Error('The API address is missing from app configuration.');
  return value.replace(/\/$/, '');
}

/** Persists the API access token for the current platform. */
export async function setAccessToken(token: string) {
  accessToken = token;
  accessTokenLoaded = true;
  if (Platform.OS === 'web') window.localStorage.setItem(ACCESS_TOKEN_KEY, token);
  else await SecureStore.setItemAsync(ACCESS_TOKEN_KEY, token);
}

/** Reads the API access token, restoring it from platform storage when needed. */
export async function getAccessToken() {
  if (!accessTokenLoaded) {
    accessToken = Platform.OS === 'web'
      ? window.localStorage.getItem(ACCESS_TOKEN_KEY)
      : await SecureStore.getItemAsync(ACCESS_TOKEN_KEY);
    accessTokenLoaded = true;
  }
  return accessToken;
}

/** Clears the in-memory and persisted API access token. */
export async function clearAccessToken() {
  accessToken = null;
  accessTokenLoaded = true;
  if (Platform.OS === 'web') window.localStorage.removeItem(ACCESS_TOKEN_KEY);
  else await SecureStore.deleteItemAsync(ACCESS_TOKEN_KEY);
}

const request = createApiRequester({
  getAccessToken,
  clearAccessToken,
  getApiBaseUrl: apiBaseUrl,
});

/** Gets the organizations associated with the signed-in user. */
export function getOrganizations() { return request<Organization[]>('/households'); }

/** Creates an organization for the signed-in user. */
export function createOrganization(values: { name: string; description: string }) {
  return request<Organization>('/households', { method: 'POST', body: JSON.stringify(values) });
}
/** Organization task shown in the member's task list. */
export type OrganizationTask = {
  id: string;
  organizationId: string;
  organizationName: string;
  title: string;
  createdAt: string;
  completed: boolean;
};

/** Gets tasks from all groups the signed-in user belongs to. */
export function getMyTasks() { return request<OrganizationTask[]>('/households/tasks'); }

/** Gets the tasks for a group the signed-in user belongs to. */
export function getOrganizationTasks(id: string) {
  return request<OrganizationTask[]>('/households/' + id + '/tasks');
}

/** Creates a task in a group. */
export function createOrganizationTask(id: string, title: string) {
  return request<OrganizationTask>('/households/' + id + '/tasks', {
    method: 'POST', body: JSON.stringify({ title }),
  });
}

/** Deletes a task from a group. */
export function deleteOrganizationTask(groupId: string, taskId: string) {
  return request<void>('/households/' + groupId + '/tasks/' + taskId, { method: 'DELETE' });
}

/** Updates a task's completion state for the signed-in user. */
export function setTaskCompletion(id: string, completed: boolean) {
  return request<void>('/households/tasks/' + id + '/completion', {
    method: 'PUT', body: JSON.stringify({ completed }),
  });
}

/** Updates a group's name and description. */
export function updateOrganization(id: string, values: { name: string; description: string }) {
  return request<Organization>('/households/' + id, {
    method: 'PUT', body: JSON.stringify(values),
  });
}

/** Deletes a group owned by the signed-in user. */
export function deleteOrganization(id: string) {
  return request<void>('/households/' + id, { method: 'DELETE' });
}

/** Leaves a group as a member. */
export function leaveOrganization(id: string) {
  return request<void>('/households/' + id + '/membership/me', { method: 'DELETE' });
}
