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
