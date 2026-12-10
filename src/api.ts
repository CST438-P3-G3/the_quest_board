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
export function getOrganizations() { return request<Organization[]>('/organizations'); }

/** Creates an organization for the signed-in user. */
export function createOrganization(values: { name: string; description: string }) {
  return request<Organization>('/organizations', { method: 'POST', body: JSON.stringify(values) });
}
