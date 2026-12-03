/** Configuration for the authenticated JSON API requester. */
export interface ApiRequesterOptions {
  /** Reads the currently persisted API token. */
  getAccessToken: () => Promise<string | null>;
  /** Removes the persisted API token. */
  clearAccessToken: () => Promise<void>;
  /** Returns the active platform's API base URL. */
  getApiBaseUrl: () => string;
  /** Optional fetch implementation, primarily for tests. */
  fetchImpl?: typeof fetch;
}

/** Creates a function that sends authenticated JSON requests and handles API errors. */
export function createApiRequester(options: ApiRequesterOptions): <T>(path: string, init?: RequestInit) => Promise<T>;
