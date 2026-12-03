-- Creates a dedicated user for Playwright E2E authentication.
INSERT INTO app_user (
    id,
    email,
    email_verified,
    display_name,
    system_role
)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'e2e-user@questboard.test',
    TRUE,
    'E2E Test User',
    'USER'
)
ON CONFLICT (email) DO NOTHING;