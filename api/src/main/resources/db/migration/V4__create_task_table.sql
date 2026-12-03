CREATE TABLE task (
    id UUID PRIMARY KEY,
    household_id UUID NOT NULL,
    created_by_user_id UUID NOT NULL,
    assignee_user_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(255) NOT NULL,
    point_value INTEGER NOT NULL,
    location VARCHAR(255) NOT NULL,

    CONSTRAINT fk_task_household
        FOREIGN KEY (household_id)
        REFERENCES household(id),

    CONSTRAINT fk_task_created_by
        FOREIGN KEY (created_by_user_id)
        REFERENCES app_user(id),

    CONSTRAINT fk_task_assignee
        FOREIGN KEY (assignee_user_id)
        REFERENCES app_user(id)
);