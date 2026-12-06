CREATE TABLE household (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(1000) NOT NULL DEFAULT '',
    created_by_user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_household_name_not_blank CHECK (length(trim(name)) > 0)
);

CREATE TABLE household_member (
    id UUID PRIMARY KEY,
    household_id UUID NOT NULL REFERENCES household(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    role VARCHAR(16) NOT NULL DEFAULT 'MEMBER',
    joined_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (household_id, user_id),
    CONSTRAINT chk_household_member_role CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER'))
);
CREATE INDEX idx_household_member_user_id ON household_member(user_id);

CREATE TABLE task (
    id UUID PRIMARY KEY,
    household_id UUID NOT NULL REFERENCES household(id) ON DELETE CASCADE,
    created_by_user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    assignee_user_id UUID REFERENCES app_user(id) ON DELETE SET NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    point_value INTEGER NOT NULL DEFAULT 0 CHECK (point_value >= 0),
    due_at TIMESTAMPTZ,
    location TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_task_name_not_blank CHECK (length(trim(name)) > 0)
);
CREATE INDEX idx_task_household_id ON task(household_id);

CREATE TABLE task_completion (
    id UUID PRIMARY KEY,
    task_id UUID NOT NULL REFERENCES task(id) ON DELETE CASCADE,
    completed_by_user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    points_awarded INTEGER NOT NULL DEFAULT 0 CHECK (points_awarded >= 0),
    completed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (task_id, completed_by_user_id)
);

INSERT INTO household (id, name, description, created_by_user_id, created_at)
SELECT id, name, description, created_by, created_at FROM organizations;

INSERT INTO household_member (id, household_id, user_id, role, joined_at)
SELECT gen_random_uuid(), organization_id, user_id, role, joined_at FROM organization_membership;

INSERT INTO task (id, household_id, created_by_user_id, name, created_at)
SELECT id, organization_id, created_by, title, created_at FROM organization_task;

INSERT INTO task_completion (id, task_id, completed_by_user_id, points_awarded, completed_at)
SELECT gen_random_uuid(), task_id, user_id, 0, completed_at FROM organization_task_completion;

DROP TABLE organization_task_completion;
DROP TABLE organization_task;
DROP TABLE organization_membership;
DROP TABLE organizations;
