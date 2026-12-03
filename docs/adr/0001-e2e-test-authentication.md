# ADR-0001: E2E Test Authentication

**Status:** Proposed
**Date:** 2026-12-02
**Deciders:** Eashwar Sridharan (hypermarx)
**Supersedes:** None
**Related PR(s):** 

---

## Context

As per project requirements, this project uses GitHub and Google for authentication.
Playwright is used to perform end-to-end tests for the web application, but cannot reliably perform
authentication on its own due to rate limits and bot detection.


## Options considered

| Option                   | Pros                     | Cons                               |
|--------------------------|--------------------------|------------------------------------|
| Test-only authentication | Tests run properly in CI | Test database requires seeded data |
## Decision

We will use a test-only authentication endpoint in the Spring backend, activated and only
existent through a dedicated
profile, also as per project requirements.  The seeded E2E user will
be retrieved from the database, and the JWT and associated user information
will be sent to the playwright test.

## Consequences

- **Good:** End-to-end tests do not depend on external OAuth providers that playwright may perform flakily with,
while the tests still exercise actual backend authorization.
- **Bad:** Playwright setup depends on backend being available
- Test database needs properly seeded data.