ALTER TABLE household
    ADD COLUMN description VARCHAR(1000) NOT NULL DEFAULT '',
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD CONSTRAINT chk_household_name_not_blank CHECK (length(trim(name)) > 0),
    ADD CONSTRAINT fk_household_created_by_user
        FOREIGN KEY (created_by_user_id) REFERENCES app_user(id) ON DELETE RESTRICT;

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

INSERT INTO household_member (id, household_id, user_id, role)
SELECT gen_random_uuid(), id, created_by_user_id, 'OWNER' FROM household;
