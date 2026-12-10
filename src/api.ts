import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';
import { createApiRequester } from './api-requester.mjs';

let accessToken: string | null = null;
let accessTokenLoaded = false;
const ACCESS_TOKEN_KEY = 'quest_board_access_token';

/** Household returned by the authenticated household API. */
export type Household = {
  id: string;
  name: string;
  description: string;
  role: string;
  createdAt: string;
};

/** Existing household a user without membership can join. */
export type AvailableHousehold = {
  id: string;
  name: string;
  description: string;
  memberCount: number;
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

/** Gets the households associated with the signed-in user. */
export function getHouseholds() { return request<Household[]>('/households'); }

/** Gets the existing households available to join. */
export function getAvailableHouseholds() {
  return request<AvailableHousehold[]>('/households/available');
}

/** Joins an existing household as a member. */
export function joinHousehold(id: string) {
  return request<Household>('/households/' + id + '/membership/me', { method: 'POST' });
}

/** Creates a household for the signed-in user. */
export function createHousehold(values: { name: string; description?: string }) {
  return request<Household>('/households', { method: 'POST', body: JSON.stringify(values) });
}
/** Household task shown in the member's task list. */
export type HouseholdTask = {
  id: string;
  householdId: string;
  householdName: string;
  title: string;
  createdAt: string;
  completed: boolean;
};

/** Gets tasks from all groups the signed-in user belongs to. */
export function getMyTasks() { return request<HouseholdTask[]>('/households/tasks'); }

/** Gets the tasks for a group the signed-in user belongs to. */
export function getHouseholdTasks(id: string) {
  return request<HouseholdTask[]>('/households/' + id + '/tasks');
}

/** Creates a task in a group. */
export function createHouseholdTask(id: string, title: string) {
  return request<HouseholdTask>('/households/' + id + '/tasks', {
    method: 'POST', body: JSON.stringify({ title }),
  });
}

/** Deletes a task from a group. */
export function deleteHouseholdTask(groupId: string, taskId: string) {
  return request<void>('/households/' + groupId + '/tasks/' + taskId, { method: 'DELETE' });
}

/** Updates a task's completion state for the signed-in user. */
export function setTaskCompletion(id: string, completed: boolean) {
  return request<void>('/households/tasks/' + id + '/completion', {
    method: 'PUT', body: JSON.stringify({ completed }),
  });
}

/** Updates a group's name and description. */
export function updateHousehold(id: string, values: { name: string; description: string }) {
  return request<Household>('/households/' + id, {
    method: 'PUT', body: JSON.stringify(values),
  });
}

/** Deletes a group owned by the signed-in user. */
export function deleteHousehold(id: string) {
  return request<void>('/households/' + id, { method: 'DELETE' });
}

/** Leaves a group as a member. */
export function leaveHousehold(id: string) {
  return request<void>('/households/' + id + '/membership/me', { method: 'DELETE' });
}
