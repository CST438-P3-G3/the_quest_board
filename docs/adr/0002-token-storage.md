# ADR-0002: Platform Specific Token Storage

**Status:** Accepted  
**Date:** 2026-12-09  
**Deciders:** The Quest Board team  
**Supersedes:** None  
**Related PR(s):** [PR #42](https://github.com/CST438-P3-G3/the_quest_board/pull/42)

---

## Context

The Quest Board uses one Expo and React Native client for web and Android. After a successful
GitHub or Google sign in, the API returns an application JWT. The client must keep that token
available while the user is signed in and restore the session when the application starts.

The two supported platforms do not provide the same storage capabilities. Android provides
native secure storage through Expo SecureStore, while the browser provides web storage APIs.

## Options considered

| Option | Advantages | Disadvantages |
|---|---|---|
| Browser local storage on every platform | One implementation and simple session restoration | Does not use native secure storage on Android |
| Expo SecureStore on every platform | Uses secure native storage where available | Not the browser storage mechanism used by this project |
| Platform specific storage | Uses SecureStore on native platforms and browser storage on web | Requires separate platform branches in the storage helper |

## Decision

The client uses platform specific storage:

* Web stores the API access token and public user information in `window.localStorage`.
* Android stores the API access token and public user information with Expo SecureStore.
* The API access token is also kept in memory while the application is running.
* Signing out clears both the in memory token and the persisted token.
* Account deletion also clears the saved session on the client.

## Consequences

### Positive consequences

* Android uses the platform secure storage provided by Expo SecureStore.
* Web and Android can restore a signed in session after the application restarts.
* The same API helper controls reading, writing, and clearing the access token.
* Sign out removes the persisted client session.

### Negative consequences

* Web local storage is exposed to JavaScript running in the page, so the web application must
  prevent cross site scripting vulnerabilities.
* The client must maintain separate web and native storage branches.
* Clearing a JWT signing secret on the server can invalidate existing client tokens, requiring
  users to sign in again.

## Implementation evidence

* [`src/api.ts`](../../src/api.ts) stores the access token in local storage on web and SecureStore
  on native platforms.
* [`src/context/auth-context.tsx`](../../src/context/auth-context.tsx) restores and clears the
  signed in session.
* [`package.json`](../../package.json) includes `expo-secure-store`.
