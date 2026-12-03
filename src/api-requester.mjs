/**
 * Creates an authenticated JSON API requester.
 * @param {{getAccessToken: () => Promise<string | null>, clearAccessToken: () => Promise<void>, getApiBaseUrl: () => string, fetchImpl?: typeof fetch}} options
 */
export function createApiRequester({ getAccessToken, clearAccessToken, getApiBaseUrl, fetchImpl = fetch }) {
  return async function request(path, init = {}) {
    const token = await getAccessToken();
    if (!token) throw new Error('Please sign in again to continue.');

    const response = await fetchImpl(`${getApiBaseUrl().replace(/\/$/, '')}${path}`, {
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
      const problem = await response.json().catch(() => null);
      throw new Error(problem?.detail ?? problem?.title ?? `Request failed (${response.status}).`);
    }

    if (response.status === 204) return undefined;
    return response.json();
  };
}
