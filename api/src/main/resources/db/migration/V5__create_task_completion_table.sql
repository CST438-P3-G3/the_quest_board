CREATE TABLE task_completion (
    id UUID PRIMARY KEY,
    task_id UUID NOT NULL,
    completed_by_user_id UUID NOT NULL,
    points_awarded INTEGER NOT NULL,

    CONSTRAINT fk_task_completion_task
        FOREIGN KEY (task_id)
        REFERENCES task(id),

    CONSTRAINT fk_task_completion_user
        FOREIGN KEY (completed_by_user_id)
        REFERENCES app_user(id)
);