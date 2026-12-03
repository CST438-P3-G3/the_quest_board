CREATE TABLE organization_task (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    title VARCHAR(200) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_organization_task_title_not_blank CHECK (length(trim(title)) > 0)
);

CREATE INDEX idx_organization_task_organization_id ON organization_task(organization_id);
